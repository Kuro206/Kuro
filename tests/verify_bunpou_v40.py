from pathlib import Path
import json,collections
root=Path(__file__).resolve().parents[1]
assets=root/'app/src/main/assets/courses'
old=json.loads((assets/'bunpou.json').read_text())['chapters']
paths=json.loads((assets/'bunpou_paths.json').read_text())['paths']
by={c['id']:c for c in old}
assert len(by)==665
assert len(paths['Minna no Nihongo I'])==len(paths['Minna no Nihongo II'])==25
assert paths['Minna no Nihongo I'][0]['source_ids'][0]=='bun_n5_wa'
for path,units in paths.items():
 assert len({u['number'] for u in units})==len(units)
 for u in units:
  assert u['source_ids'] and len(set(u['source_ids']))==len(u['source_ids'])
  for i in u['source_ids']:
   assert i in by
   q=by[i]['topics'][0]['questions']
   assert {x['kind'] for x in q}=={'cloze','jp_to_id','id_to_jp'}
for lv in range(1,6):
 ids=[x for u in paths[f'JLPT N{lv}'] for x in u['source_ids']]
 assert set(ids)=={c['id'] for c in old if c['level']==f'N{lv}'}
 assert len(ids)==len(set(ids))
print('PASS: 50 Minna chapters; all 665 JLPT patterns, 1995 base questions; mapping integrity (not textbook completeness).')
