"""Rebuild the one-block flask study using the existing equipment materials."""
import base64
import importlib.util
import json
import shutil
import uuid
from pathlib import Path

root = Path(__file__).resolve().parent
skill = Path.home() / '.codex/skills/blockbench-model-bridge/scripts'
spec = importlib.util.spec_from_file_location('bridge', skill / 'plan_to_bbmodel.py')
bridge = importlib.util.module_from_spec(spec)
spec.loader.exec_module(bridge)
textures, cubes, groups = [], [], {}
(root / 'textures').mkdir(exist_ok=True)


def uid(key):
    return str(uuid.uuid5(uuid.NAMESPACE_URL, 'soulcatcherplus:flask/' + key))


def material(folder, name, size=8):
    path = 'textures/' + name + '.png'
    shutil.copyfile(root.parent / folder / path, root / path)
    textures.append(dict(name=name, path=path, width=size, height=size, uuid=uid(name)))
    return len(textures) - 1


stone = material('soul-pylon', 'stone', 16)
gold = material('soul-pylon', 'gold', 16)
glass, edge, cyan = [material('iron-soul-cage', name) for name in
    ('glass', 'glass_edge', 'soul_cyan')]
vortex = material('soul-flask','soul_vortex',24)


def box(group, name, lo, hi, tex, top=None):
    faces = {}
    dx, dy, dz = [b-a for a,b in zip(lo,hi)]
    for face in ['north', 'south', 'west', 'east', 'up', 'down']:
        w,h = (dx,dz) if face in ('up','down') else (dz if face in ('east','west') else dx,dy)
        mat = top if face == 'up' and top is not None else tex
        uv = [0,0,w,h] if mat == stone else [3,3,13,13] if mat == gold else [0,0,8,8]
        if mat == vortex:
            uv = [0,0,24,24] if face in ('up','down') else [0,0,24,10.4]
        faces[face] = dict(texture=mat, uv=uv)
    cubes.append({'name':name, 'uuid':uid('part/'+name), 'from':lo, 'to':hi,
                  'origin':[(a+b)/2 for a,b in zip(lo,hi)], 'faces':faces})
    groups.setdefault(group,[]).append(name)


def square(group, name, radius, bottom, upper, tex, top=None):
    box(group,name,[-radius,bottom,-radius],[radius,upper,radius],tex,top)


# Both contact planes are centred on the pylon. The foot meets its raised 11-unit rim.
base, roof, frame, gauge = 'Foot', 'Crown', 'Lantern', 'Gauge'
square(base,'socket',5.5,0,.5,stone)
square(base,'plinth',7,.5,1.35,stone)
square(base,'dais',6.5,1.35,2.65,stone)
square(base,'lower_band',6.65,2.65,3.15,gold)
square(base,'sill',6.5,3.15,3.5,stone)
square(roof,'lintel',6.5,12.5,12.85,stone)
square(roof,'upper_band',6.65,12.85,13.35,gold)
square(roof,'dais_top',6.5,13.35,14.65,stone)
square(roof,'plinth_top',7,14.65,15.5,stone)
square(roof,'lid',5.5,15.5,16,stone)
for side in (-1,1):
    for axis in (0,2):
        def trim(name, a,b,y,h,depth,t):
            z = side*depth
            lo,hi = [a,y,z-.08],[b,y+h,z+.08]
            if axis == 0:
                lo.reverse()
                hi.reverse()
            box(base,f'{name}_{side}_{axis}',lo,hi,t)
        trim('arch',-1.6,1.6,2.03,.39,6.51,gold)
        for k in (-1,1):
            trim('leg'+str(k),k*1.76-.21,k*1.76+.21,1.49,.94,6.51,gold)
            trim('pin'+str(k),k*4.85-.33,k*4.85+.33,1.68,.64,6.51,gold)
for i,(sx,sz) in enumerate([(-1,-1),(-1,1),(1,-1),(1,1)]):
    x,z = sx*5.45,sz*5.45
    box(frame,f'post_{i}',[x-.56,3.5,z-.56],[x+.56,12.5,z+.56],stone)
    for y in (2.51,12.71):
        x1,z1 = sx*6.1,sz*6.1
        box(frame,f'clasp_{i}_{y}',[x1-.82,y,z1-.82],[x1+.82,y+.78,z1+.82],gold)
square(frame,'glass',5.32,3.45,12.55,glass)
for i in range(3):
    x,y=-4.5+i*.52,10.26+i*.52
    box(frame,f'glint_{i}',[x,y,-5.36],[x+.5,y+.5,-5.33],edge)
box(gauge,'rail',[3.97,3.5,-6.12],[6.02,12.5,-5.26],stone)
for i in range(5):
    y=4.25+i*1.625
    box(gauge,f'inset_{i}',[4.4,y,-6.18],[5.6,y+1,-6.12],edge)
    if i < 3: box('Lit',f'charge_{i}',[4.5,y,-6.22],[5.5,y+(.5 if i==2 else 1),-6.18],cyan)

# Half-full preview. The runtime renderer scales the liquid from the sill.
square('Liquid','reservoir',5.19,3.5,8,vortex)

plan = dict(name='Soul Flask', model_identifier='soulcatcherplus:soul_flask', model_format='free',
            target_size=dict(minecraft_blocks=[1,1,1],blockbench_units=[16,16,16]),
            texture_width=8, texture_height=8, textures=textures,cubes=cubes,
            groups=[dict(name=g,uuid=uid('group/'+g),origin=[0,0,0],children=v) for g,v in groups.items()])
# The study previews 2,500 souls. Export uses the complete first indicator as a template.
model,warnings=bridge.convert(plan)
for tex in model['textures']:
    tex['source']='data:image/png;base64,'+base64.b64encode((root/tex['relative_path']).read_bytes()).decode()
for name,value in [('plan.json',plan),('soul_flask.bbmodel',model)]:
    (root/name).write_text(json.dumps(value,indent=2)+'\n',encoding='utf-8')
print(len(plan['cubes']), 'cuboids', warnings)
