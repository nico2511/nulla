# Jeux d'icônes au trait (viewBox 24, trait 1,75, coins nets)
I = {
 'eclair':  '<path d="M13.5 2.5L5 13.5h6.5l-1 8 8.5-11h-6.5z"/>',
 'cible':   '<circle cx="12" cy="12" r="8.5"/><circle cx="12" cy="12" r="3" fill="currentColor"/>',
 'plein':   '<circle cx="12" cy="12" r="8.5"/><circle cx="12" cy="12" r="5.5" fill="currentColor" stroke="none"/>',
 'silhouette':'<circle cx="12" cy="8" r="4"/><path d="M4 21v-1.5A5.5 5.5 0 0 1 9.5 14h5a5.5 5.5 0 0 1 5.5 5.5V21"/>',
 'duo':     '<circle cx="9" cy="8.5" r="3.5"/><path d="M2.5 20.5v-1A5 5 0 0 1 7.5 14.5h3a5 5 0 0 1 5 5v1"/><path d="M15.5 5a3.5 3.5 0 0 1 0 7"/><path d="M18.5 14.7a5 5 0 0 1 3 4.6v1.2"/>',
 'cloche':  '<path d="M6 16.5V11a6 6 0 0 1 12 0v5.5l1.5 2h-15z"/><path d="M10 21.5h4"/>',
 'engrenage':'<circle cx="12" cy="12" r="3"/><path d="M12 2.5v3M12 18.5v3M2.5 12h3M18.5 12h3M5.3 5.3l2.1 2.1M16.6 16.6l2.1 2.1M5.3 18.7l2.1-2.1M16.6 7.4l2.1-2.1"/><circle cx="12" cy="12" r="6.5"/>',
 'boite':   '<path d="M3 7.5L12 3l9 4.5v9L12 21l-9-4.5z"/><path d="M3 7.5l9 4.5 9-4.5M12 12v9"/>',
 'plus':    '<path d="M12 4.5v15M4.5 12h15"/>',
 'nouveau': '<path d="M4 5h9M4 5v15h15v-9"/><path d="M17 3.5l3.5 3.5-8 8H9v-3.5z"/>',
}
def svg(name, cls='di'):
    return f'<svg class="{cls}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="square" stroke-linejoin="miter">{I[name]}</svg>'
SETS = {
 'A': ('Signal', ['cible','silhouette','cloche']),
 'B': ('Direct', ['eclair','duo','boite']),
 'C': ('Radio',  ['plein','duo','engrenage']),
}
