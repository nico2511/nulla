st=open('_status.inc').read()
for t in ['rams','papier','brutal']:
  for s in ['maintenant','conversation']:
    open(f'{t}-{s}.html','w').write(open(f'_{s}.tpl').read().replace('{{T}}',t).replace('{{STATUS}}',st))
