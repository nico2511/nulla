/*
 * Copyright (C) 2017 Moez Bhatti <moez.bhatti@gmail.com>
 *
 * This file is part of QKSMS.
 *
 * QKSMS is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * QKSMS is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with QKSMS.  If not, see <http://www.gnu.org/licenses/>.
 */
package dev.octoshrimpy.quik.feature.main

import android.Manifest
import android.animation.ObjectAnimator
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.view.GravityCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProviders
import androidx.recyclerview.widget.ItemTouchHelper
import com.google.android.material.snackbar.Snackbar
import com.jakewharton.rxbinding2.view.clicks
import com.jakewharton.rxbinding2.widget.textChanges
import com.uber.autodispose.android.lifecycle.scope
import com.uber.autodispose.autoDisposable
import dagger.android.AndroidInjection
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.ExternalNavigator
import dev.octoshrimpy.quik.common.androidxcompat.drawerOpen
import dev.octoshrimpy.quik.common.base.QkThemedActivity
import android.widget.Toast
import dev.octoshrimpy.quik.common.crash.NullaCrashReporter
import dev.octoshrimpy.quik.common.util.EdgeToEdge
import dev.octoshrimpy.quik.common.util.extensions.autoScrollToStart
import dev.octoshrimpy.quik.common.util.extensions.dismissKeyboard
import dev.octoshrimpy.quik.common.util.extensions.getColorCompat
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.common.util.extensions.scrapViews
import dev.octoshrimpy.quik.common.util.extensions.setBackgroundTint
import dev.octoshrimpy.quik.common.util.extensions.setTint
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.common.widget.TextInputDialog
import dev.octoshrimpy.quik.feature.blocking.BlockingDialog
import dev.octoshrimpy.quik.databinding.MainActivityBinding
import dev.octoshrimpy.quik.databinding.MainPermissionHintBinding
import dev.octoshrimpy.quik.databinding.MainSyncingBinding
import dev.octoshrimpy.quik.feature.camerapill.CameraPillActivityDelegate
import dev.octoshrimpy.quik.feature.changelog.ChangelogDialog
import dev.octoshrimpy.quik.feature.conversations.ConversationItemTouchCallback
import dev.octoshrimpy.quik.feature.conversations.ConversationsAdapter
import dev.octoshrimpy.quik.feature.conversations.MaintenantConversationsAdapter
import dev.octoshrimpy.quik.model.InboxBucket
import dev.octoshrimpy.quik.model.NullaDockMode
import dev.octoshrimpy.quik.manager.ChangelogManager
import dev.octoshrimpy.quik.repository.SyncRepository
import io.reactivex.Observable
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.subjects.PublishSubject
import io.reactivex.subjects.Subject
import javax.inject.Inject

class MainActivity : QkThemedActivity(), MainView {

    @Inject lateinit var blockingDialog: BlockingDialog
    @Inject lateinit var disposables: CompositeDisposable
    @Inject lateinit var externalNavigator: ExternalNavigator
    @Inject lateinit var conversationsAdapter: ConversationsAdapter
    @Inject lateinit var maintenantAdapter: MaintenantConversationsAdapter
    @Inject lateinit var maintenantChromeBinder: MaintenantInboxChromeBinder
    @Inject lateinit var drawerBadgesExperiment: DrawerBadgesExperiment
    @Inject lateinit var searchAdapter: SearchAdapter
    @Inject lateinit var itemTouchCallback: ConversationItemTouchCallback
    @Inject lateinit var viewModelFactory: ViewModelProvider.Factory
    @Inject lateinit var cameraPillDelegate: CameraPillActivityDelegate

    private lateinit var binding: MainActivityBinding
    private lateinit var snackbarBinding: MainPermissionHintBinding
    private lateinit var syncingBinding: MainSyncingBinding

    override val onNewIntentIntent: Subject<Intent> = PublishSubject.create()
    override val activityResumedIntent: Subject<Boolean> = PublishSubject.create()
    override val queryChangedIntent by lazy { binding.toolbarSearch.textChanges() }
    override val composeIntent by lazy { binding.nullaDock.composeClicks }
    override val dockModeIntent by lazy { binding.nullaDock.modeSelected }
    override val drawerToggledIntent: Observable<Boolean> by lazy {
        binding.drawerLayout.drawerOpen(Gravity.START)
    }
    override val homeIntent: Subject<Unit> = PublishSubject.create()
    override val navigationIntent: Observable<NavItem> by lazy {
        Observable.merge(
            listOf(
                backPressedSubject,
                binding.drawer.inbox.clicks().map { NavItem.INBOX },
                binding.drawer.archived.clicks().map { NavItem.ARCHIVED },
                binding.drawer.backup.clicks().map { NavItem.BACKUP },
                binding.drawer.scheduled.clicks().map { NavItem.SCHEDULED },
                binding.drawer.blocking.clicks().map { NavItem.BLOCKING },
                binding.drawer.messageUtils.clicks().map { NavItem.MESSAGE_UTILS },
                binding.drawer.settings.clicks().map { NavItem.SETTINGS },
                binding.drawer.about.clicks().map { NavItem.ABOUT },
                binding.drawer.invite.clicks().map { NavItem.INVITE })
        )
    }
    override val optionsItemIntent: Subject<Int> = PublishSubject.create()
    override val dismissRatingIntent by lazy { binding.drawer.rateDismiss.clicks() }
    override val rateIntent by lazy { binding.drawer.rateOkay.clicks() }
    override val conversationsSelectedIntent by lazy {
        Observable.merge(conversationsAdapter.selectionChanges, maintenantAdapter.selectionChanges)
    }
    override val confirmDeleteIntent: Subject<List<Long>> = PublishSubject.create()
    override val renameConversationIntent: Subject<String> = PublishSubject.create()
    override val swipeConversationIntent by lazy { itemTouchCallback.swipes }
    override val changelogMoreIntent by lazy { changelogDialog.moreClicks }
    override val undoArchiveIntent: Subject<Unit> = PublishSubject.create()
    override val snackbarButtonIntent: Subject<Unit> = PublishSubject.create()

    private val viewModel by lazy {
        ViewModelProviders.of(this, viewModelFactory)[MainViewModel::class.java]
    }
    private val toggle by lazy {
        ActionBarDrawerToggle(
            this,
            binding.drawerLayout,
            binding.toolbar,
            R.string.main_drawer_open_cd,
            0
        )
    }
    private val itemTouchHelper by lazy { ItemTouchHelper(itemTouchCallback) }
    private val progressAnimator by lazy {
        ObjectAnimator.ofInt(syncingBinding.syncingProgress, "progress", 0, 0)
    }
    private val changelogDialog by lazy { ChangelogDialog(this) }
    private val backPressedSubject: Subject<NavItem> = PublishSubject.create()
    private var crashBannerRoot: View? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        AndroidInjection.inject(this)
        super.onCreate(savedInstanceState)
        binding = MainActivityBinding.inflate(layoutInflater)
        setContentView(binding.root)
        cameraPillDelegate.attach(this)
        // The large screen title and the selection label live in custom views.
        // Leave the default action-bar title off so "0 selected" does not show.
        supportActionBar?.setDisplayShowTitleEnabled(false)
        viewModel.bindView(this)
        onNewIntentIntent.onNext(intent)

        snackbarBinding = MainPermissionHintBinding.bind(binding.snackbar.inflate()).also {
            it.snackbarButton.clicks()
                .autoDisposable(scope(Lifecycle.Event.ON_DESTROY))
                .subscribe(snackbarButtonIntent)
        }

        bindCrashReportBannerIfNeeded()

        syncingBinding = MainSyncingBinding.bind(binding.syncing.inflate()).also {
            val status = getColorCompat(R.color.ramsGreen)
            it.syncingProgress.progressTintList = ColorStateList.valueOf(status)
            it.syncingProgress.indeterminateTintList = ColorStateList.valueOf(status)
        }

        toggle.syncState()
        showBackButton(false)
        binding.toolbar.setNavigationOnClickListener {
            dismissKeyboard()
            homeIntent.onNext(Unit)
        }

        itemTouchCallback.adapter = conversationsAdapter
        conversationsAdapter.autoScrollToStart(binding.recyclerView)
        maintenantAdapter.autoScrollToStart(binding.recyclerView)

        binding.drawerLayout.addDrawerListener(object : androidx.drawerlayout.widget.DrawerLayout.SimpleDrawerListener() {
            override fun onDrawerOpened(drawerView: android.view.View) {
                cameraPillDelegate.setHostObscured(true)
            }

            override fun onDrawerClosed(drawerView: android.view.View) {
                cameraPillDelegate.setHostObscured(false)
            }
        })

        // Set the theme color tint to the recyclerView, progressbar, and FAB
        theme
                .autoDisposable(scope())
                .subscribe {
                    val accent = colors.accentColor()
                    tintAccentMarks(binding.drawer.root, accent)
                    binding.drawer.rateOkay.setTextColor(resolveThemeColor(android.R.attr.textColorPrimary))
                    val states = arrayOf(
                            intArrayOf(android.R.attr.state_activated),
                            intArrayOf(-android.R.attr.state_activated))

                    ColorStateList(states, intArrayOf(
                        resolveThemeColor(android.R.attr.textColorPrimary),
                        resolveThemeColor(android.R.attr.textColorSecondary)
                    ))
                        .let { tintList ->
                            binding.drawer.inboxIcon.imageTintList = tintList
                            binding.drawer.archivedIcon.imageTintList = tintList
                        }

                    val status = getColorCompat(R.color.ramsGreen)
                    syncingBinding.syncingProgress.progressTintList =
                        ColorStateList.valueOf(status)
                    syncingBinding.syncingProgress.indeterminateTintList =
                        ColorStateList.valueOf(status)
                    binding.drawer.rateIcon.setTint(resolveThemeColor(android.R.attr.textColorSecondary))
                    conversationsAdapter.notifyDataSetChanged()
                }
    }

    override fun onNewIntent(intent: Intent?) =
        intent?.let {
            super.onNewIntent(intent)
            it.run(onNewIntentIntent::onNext)
        } ?: Unit

    override fun render(state: MainState) {
        if (state.hasError) {
            finish()
            return
        }

        conversationsAdapter.hasScheduledConversation = state.scheduledConversationIds

        val addContact = when (state.page) {
            is Inbox -> state.page.addContact
            is Archived -> state.page.addContact
            else -> false
        }

        val markPinned = when (state.page) {
            is Inbox -> state.page.markPinned
            is Archived -> state.page.markPinned
            else -> true
        }

        val markRead = when (state.page) {
            is Inbox -> state.page.markRead
            is Archived -> state.page.markRead
            else -> true
        }

        val moveToPeople = when (state.page) {
            is Inbox -> state.page.moveToPeople
            else -> false
        }

        val moveToServices = when (state.page) {
            is Inbox -> state.page.moveToServices
            else -> false
        }

        val selectedConversations = when (state.page) {
            is Inbox -> state.page.selected
            is Archived -> state.page.selected
            else -> 0
        }
        val showSearch = (state.page is Inbox && selectedConversations == 0) || state.page is Searching
        binding.toolbarSearch.setVisible(showSearch)
        binding.toolbarTitle.setVisible(binding.toolbarSearch.visibility != View.VISIBLE)
        binding.emptyMark.setVisible(state.page !is Searching)

        binding.nullaDock.setActiveMode(state.dockMode)
        binding.nullaDock.setBadges(state.dockBadges)

        val maintenantInbox = state.page is Inbox && state.dockMode == NullaDockMode.MAINTENANT
        binding.maintenantChrome.root.isVisible = maintenantInbox && state.page is Inbox &&
            (state.page as Inbox).selected == 0
        if (binding.maintenantChrome.root.isVisible) {
            val chrome = state.maintenantChrome
            binding.maintenantChrome.maintenantDate.text = chrome.dateLabel
            binding.maintenantChrome.maintenantStat.text = getString(
                R.string.nulla_maintenant_stat,
                chrome.serviceSignals,
                chrome.peopleWaiting,
            )
            binding.maintenantChrome.maintenantLocalMeta.text = getString(
                R.string.nulla_maintenant_local_meta,
                chrome.servicesSorted,
            )
            val section = binding.maintenantChrome.maintenantSection
            section.isVisible = chrome.peopleWaiting > 0
            binding.maintenantChrome.maintenantSectionCount.text = chrome.peopleWaiting.toString()
            maintenantChromeBinder.bind(binding.maintenantChrome, chrome, binding.root)
            val hasSurface = chrome.otpCards.isNotEmpty() ||
                chrome.peopleWaiting > 0
            if (hasSurface && maintenantAdapter.itemCount == 0) {
                binding.empty.isVisible = false
            }
        }

        binding.toolbar.menu.apply {
            findItem(R.id.select_all)?.isVisible =
                (conversationsAdapter.itemCount > 1) && selectedConversations != 0
            findItem(R.id.archive)?.isVisible =
                state.page is Inbox && selectedConversations != 0
            findItem(R.id.unarchive)?.isVisible =
                state.page is Archived && selectedConversations != 0
            findItem(R.id.delete)?.isVisible = selectedConversations != 0
            findItem(R.id.add)?.isVisible = addContact && selectedConversations != 0
            findItem(R.id.pin)?.isVisible = markPinned && selectedConversations != 0
            findItem(R.id.unpin)?.isVisible = !markPinned && selectedConversations != 0
            findItem(R.id.read)?.isVisible = ( markRead && selectedConversations != 0 ) ||
                    selectedConversations > 1
            findItem(R.id.unread)?.isVisible = ( !markRead && selectedConversations != 0 ) ||
                    selectedConversations > 1
            findItem(R.id.block)?.isVisible = selectedConversations != 0
            findItem(R.id.rename)?.isVisible = selectedConversations == 1
            findItem(R.id.move_to_people)?.isVisible = moveToPeople
            findItem(R.id.move_to_services)?.isVisible = moveToServices
            val selectionIconTint = resolveThemeColor(android.R.attr.textColorPrimary)
            sequenceOf(
                R.id.select_all,
                R.id.archive,
                R.id.unarchive,
                R.id.delete,
                R.id.add,
                R.id.pin,
                R.id.unpin,
                R.id.read,
                R.id.unread,
                R.id.block,
                R.id.rename,
                R.id.move_to_people,
                R.id.move_to_services,
            ).forEach { id ->
                findItem(id)?.icon?.mutate()?.setTint(selectionIconTint)
            }
        }

        binding.drawer.rateLayout.setVisible(state.showRating)

        val showDock = state.page is Inbox
        binding.nullaDock.setVisible(showDock)
        val empty = binding.empty.takeIf { state.page is Inbox || state.page is Archived }
        conversationsAdapter.emptyView = empty
        maintenantAdapter.emptyView = empty
        searchAdapter.emptyView = binding.empty.takeIf { state.page is Searching }

        when (state.page) {
            is Inbox -> {
                showBackButton(state.page.selected > 0)
                title = when {
                    state.page.selected > 0 ->
                        getString(R.string.main_title_selected, state.page.selected)
                    else -> when (state.dockMode) {
                        NullaDockMode.MAINTENANT -> getString(R.string.nulla_screen_maintenant)
                        NullaDockMode.PERSONNES -> getString(R.string.nulla_screen_personnes)
                        NullaDockMode.SERVICES -> getString(R.string.nulla_screen_services)
                    }
                }
                val listAdapter = maintenantAdapter
                maintenantAdapter.inboxBucket = when (state.dockMode) {
                    NullaDockMode.MAINTENANT -> InboxBucket.PEOPLE
                    NullaDockMode.PERSONNES -> InboxBucket.PEOPLE
                    NullaDockMode.SERVICES -> InboxBucket.SERVICES
                }
                if (binding.recyclerView.adapter !== listAdapter) {
                    binding.recyclerView.adapter = listAdapter
                }
                listAdapter.updateData(state.page.data)
                itemTouchCallback.adapter = listAdapter
                itemTouchHelper.attachToRecyclerView(binding.recyclerView)
                binding.emptyMessage.setText(
                    when (state.dockMode) {
                        NullaDockMode.MAINTENANT -> R.string.inbox_empty_maintenant
                        NullaDockMode.PERSONNES -> R.string.inbox_empty_personnes
                        NullaDockMode.SERVICES -> R.string.inbox_empty_services
                    }
                )
            }

            is Searching -> {
                showBackButton(true)
                if (binding.recyclerView.adapter !== searchAdapter) binding.recyclerView.adapter = searchAdapter
                searchAdapter.data = state.page.data ?: listOf()
                itemTouchHelper.attachToRecyclerView(null)
                binding.emptyMessage.setText(R.string.inbox_search_empty_text)
            }

            is Archived -> {
                showBackButton(state.page.selected > 0)
                title = when (state.page.selected != 0) {
                    true -> getString(R.string.main_title_selected, state.page.selected)
                    false -> getString(R.string.title_archived)
                }
                if (binding.recyclerView.adapter !== conversationsAdapter)
                    binding.recyclerView.adapter = conversationsAdapter
                conversationsAdapter.updateData(state.page.data)
                itemTouchHelper.attachToRecyclerView(null)
                binding.emptyMessage.setText(R.string.archived_empty_text)
            }

            else -> {}
        }

        binding.drawer.inbox.isActivated = state.page is Inbox
        binding.drawer.archived.isActivated = state.page is Archived

        if (binding.drawerLayout.isDrawerOpen(GravityCompat.START) && !state.drawerOpen)
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        else if (!binding.drawerLayout.isDrawerVisible(GravityCompat.START) && state.drawerOpen)
            binding.drawerLayout.openDrawer(GravityCompat.START)

        when (state.syncing) {
            is SyncRepository.SyncProgress.Idle -> {
                syncingBinding.root.isVisible = false
                snackbarBinding.root.isVisible = (!state.defaultSms ||
                        !state.smsPermission ||
                        !state.contactPermission ||
                        !state.notificationPermission)
            }

            is SyncRepository.SyncProgress.Running -> {
                syncingBinding.root.isVisible = true
                syncingBinding.syncingProgress.max = state.syncing.max
                progressAnimator.apply {
                    setIntValues(syncingBinding.syncingProgress.progress, state.syncing.progress)
                }.start()
                syncingBinding.syncingProgress.isIndeterminate = state.syncing.indeterminate
                snackbarBinding.root.isVisible = false
            }

            is SyncRepository.SyncProgress.ParsingEmojis -> {
                syncingBinding.root.isVisible = true
                syncingBinding.syncingLabel.setText(getString(R.string.main_sync_emojis))
                syncingBinding.syncingProgress.max = state.syncing.max
                progressAnimator.apply {
                    setIntValues(syncingBinding.syncingProgress.progress, state.syncing.progress)
                }.start()
                syncingBinding.syncingProgress.isIndeterminate = state.syncing.indeterminate
                snackbarBinding.root.isVisible = false
            }
        }

        when {
            !state.defaultSms -> {
                snackbarBinding.snackbarTitle.setText(R.string.main_default_sms_title)
                snackbarBinding.snackbarMessage.setText(R.string.main_default_sms_message)
                snackbarBinding.snackbarButton.setText(R.string.main_default_sms_change)
            }

            !state.smsPermission -> {
                snackbarBinding.snackbarTitle.setText(R.string.main_permission_required)
                snackbarBinding.snackbarMessage.setText(R.string.main_permission_sms)
                snackbarBinding.snackbarButton.setText(R.string.main_permission_allow)
            }

            !state.contactPermission -> {
                snackbarBinding.snackbarTitle.setText(R.string.main_permission_required)
                snackbarBinding.snackbarMessage.setText(R.string.main_permission_contacts)
                snackbarBinding.snackbarButton.setText(R.string.main_permission_allow)
            }

            !state.notificationPermission -> {
                snackbarBinding.snackbarTitle.setText(R.string.main_permission_required)
                snackbarBinding.snackbarMessage.setText(R.string.main_permission_notifications)
                snackbarBinding.snackbarButton.setText(R.string.main_permission_allow)
            }
        }
    }

    override fun onResume() =
        super.onResume().also { activityResumedIntent.onNext(true) }

    override fun onPause() =
        super.onPause().also { activityResumedIntent.onNext(false) }

    override fun onDestroy() =
        super.onDestroy().also { disposables.dispose() }

    override fun showBackButton(show: Boolean) =
        toggle.let {
            it.isDrawerIndicatorEnabled = !show
            it.syncState()
            it.onDrawerSlide(binding.drawer.root, if (show) 1f else 0f)
            it.drawerArrowDrawable.color = when (show) {
                true -> resolveThemeColor(android.R.attr.textColorSecondary)
                false -> resolveThemeColor(android.R.attr.textColorPrimary)
            }
        }

    override fun onBackPressed() = backPressedSubject.onNext(NavItem.BACK)

    override fun requestDefaultSms() =
        externalNavigator.showDefaultSmsDialog(this)

    override fun requestPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.READ_SMS,
            Manifest.permission.SEND_SMS,
            Manifest.permission.READ_CONTACTS
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            permissions += Manifest.permission.POST_NOTIFICATIONS

        ActivityCompat.requestPermissions(this, permissions.toTypedArray(), 0)
    }

    override fun clearSearch() {
        dismissKeyboard()
        binding.toolbarSearch.text = null
    }

    override fun clearSelection() {
        conversationsAdapter.clearSelection()
        maintenantAdapter.clearSelection()
    }

    override fun toggleSelectAll() {
        if (binding.recyclerView.adapter === maintenantAdapter) {
            maintenantAdapter.toggleSelectAll()
        } else {
            conversationsAdapter.toggleSelectAll()
        }
    }

    override fun themeChanged() = binding.recyclerView.scrapViews()

    override fun showBlockingDialog(conversations: List<Long>, block: Boolean) {
        blockingDialog.show(this, conversations, block)
    }

    override fun showDeleteDialog(conversations: List<Long>) {
        AlertDialog.Builder(this)
            .setTitle(R.string.dialog_delete_title)
            .setMessage(
                resources.getQuantityString(
                    R.plurals.dialog_delete_message,
                    conversations.size,
                    conversations.size
                )
            )
            .setPositiveButton(R.string.button_delete) { _, _ -> confirmDeleteIntent.onNext(conversations) }
            .setNegativeButton(R.string.button_cancel, null)
            .show()
    }

    override fun showRenameDialog(conversationName: String) =
        TextInputDialog(
            this,
            getString(R.string.info_name),
            renameConversationIntent::onNext
        )
            .setText(conversationName)
            .show()

    override fun showChangelog(changelog: ChangelogManager.CumulativeChangelog) =
        changelogDialog.show(changelog)

    override fun showArchivedSnackbar(countConversationsArchived: Int, isArchiving: Boolean) =
        Snackbar.make(
            binding.drawerLayout,
            if (isArchiving) {
                resources.getQuantityString(R.plurals.toast_archived, countConversationsArchived, countConversationsArchived)
            } else {
                resources.getQuantityString(R.plurals.toast_unarchived, countConversationsArchived, countConversationsArchived)
            },
            if (countConversationsArchived < 10) Snackbar.LENGTH_LONG
            else Snackbar.LENGTH_INDEFINITE
        ).let {
            it.setAction(R.string.button_undo) { undoArchiveIntent.onNext(Unit) }
            it.setActionTextColor(colors.theme().theme)
            it.show()
        }

    override fun onCreateOptionsMenu(menu: Menu?) =
        menu?.let {
            menuInflater.inflate(R.menu.main, it)
            super.onCreateOptionsMenu(it)
        } ?: false

    override fun onOptionsItemSelected(item: MenuItem) =
        optionsItemIntent.onNext(item.itemId).let { true }

    private fun bindCrashReportBannerIfNeeded() {
        if (!NullaCrashReporter.shouldShowCrashBanner(this)) return
        if (crashBannerRoot == null) {
            crashBannerRoot = binding.crashReportBanner.inflate()
        }
        val root = crashBannerRoot ?: return
        root.isVisible = true
        root.findViewById<View>(R.id.crashBannerCopy).setOnClickListener {
            if (NullaCrashReporter.copyLatestReport(this)) {
                Toast.makeText(this, R.string.crash_report_copied, Toast.LENGTH_SHORT).show()
            }
        }
        root.findViewById<View>(R.id.crashBannerShare).setOnClickListener {
            val share = NullaCrashReporter.shareLatestReportIntent(this) ?: return@setOnClickListener
            startActivity(Intent.createChooser(share, getString(R.string.crash_banner_share)))
        }
        root.findViewById<View>(R.id.crashBannerDismiss).setOnClickListener {
            NullaCrashReporter.dismissCrashBanner(this)
            root.isVisible = false
        }
    }

    private fun tintAccentMarks(root: View, color: Int) {
        if (root.tag == "accentMark") {
            root.backgroundTintList = ColorStateList.valueOf(color)
        }
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) {
                tintAccentMarks(root.getChildAt(index), color)
            }
        }
    }

    override fun drawerToggled(opened: Boolean) {
        cameraPillDelegate.setHostObscured(opened)
        if (opened) {
            dismissKeyboard()
            if (!binding.drawer.inbox.isInTouchMode) {
                binding.drawer.inbox.requestFocus()
            }
        }
    }
}
