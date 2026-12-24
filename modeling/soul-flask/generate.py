"""Rebuild the one-block flask study using the existing equipment materials."""
import base64
import importlib.util
import json
import math
import shutil
import struct
import uuid
import zlib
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
wood, light, shade = [material('soul-shaman-cuboid', 'wood' + suffix)
                      for suffix in ('', '_light', '_shade')]
glass, edge, foam, glow = [material('iron-soul-cage', name) for name in
    ('glass', 'glass_edge', 'soul_cyan', 'soul_pale')]


def soul_material():
    # One square tile. Side faces sample the middle eight rows at the same pixel density.
    palette = [(9,65,112,96), (10,109,155,111), (12,158,183,126),
               (27,199,204,141), (83,232,224,163), (173,255,248,184)]
    def pixel(x,y):
        u,v = x-11.5,y-11.5
        r = math.hypot(u,v)
        angle = math.atan2(v,u)
        wave = math.sin(r*1.25 - 2*angle + .65*math.sin(v*.8))
        eddy = math.cos(.8*u + math.sin(.9*v) + angle)
        level = round(2.4 + 1.45*wave + .8*eddy + .35*math.sin(x*63+y*21))
        return bytes(palette[max(0,min(5,level))])

    def chunk(tag, data):
        return struct.pack('>I',len(data)) + tag + data + struct.pack('>I',zlib.crc32(tag+data))

    rows = b''.join(b'\0' + b''.join(pixel(x,y) for x in range(24)) for y in range(24))
    header = struct.pack('>IIBBBBB',24,24,8,6,0,0,0)
    path = 'textures/soul_vortex.png'
    (root/path).write_bytes(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR',header)
                            + chunk(b'IDAT',zlib.compress(rows)) + chunk(b'IEND',b''))
    textures.append(dict(name='soul_vortex',path=path,width=24,height=24,uuid=uid('soul_vortex')))
    return len(textures)-1


vortex = soul_material()


def box(group, name, lo, hi, tex, top=None):
    faces = {}
    dx, dy, dz = [b-a for a,b in zip(lo,hi)]
    for face in ['north', 'south', 'west', 'east', 'up', 'down']:
        w,h = (dx,dz) if face in ('up','down') else (dz if face in ('east','west') else dx,dy)
        mat = top if face == 'up' and top is not None else tex
        uv = [0,0,w,h] if mat == stone else [3,3,13,13] if mat == gold else [0,0,8,8]
        if mat == vortex:
            uv = [0,0,24,24] if face in ('up','down') else [0,8,24,16]
        faces[face] = dict(texture=mat, uv=uv)
    cubes.append({'name':name, 'uuid':uid('part/'+name), 'from':lo, 'to':hi,
                  'origin':[(a+b)/2 for a,b in zip(lo,hi)], 'faces':faces})
    groups.setdefault(group,[]).append(name)


def square(group, name, radius, bottom, upper, tex, top=None):
    box(group,name,[-radius,bottom,-radius],[radius,upper,radius],tex,top)


base, vessel, cap, gauge, liquid = 'Pedestal', 'Glass', 'Stopper', 'Scale', 'Souls 2500'
square(base,'plinth',5.9,1,2.55,stone)
square(base,'gold_band',6,2.55,3,gold)
for i,(sx,sz) in enumerate([(-1,-1),(1,-1),(1,1),(-1,1)]):
    x,z = sx*4.85,sz*4.85
    box(base,f'foot_{i}',[x-1.25,0,z-1.25],[x+1.25,2.6,z+1.25],stone)
    box(base,f'brass_corner_{i}',[x-1.32,2.15,z-1.32],[x+1.32,3.04,z+1.32],gold)
    x,z = sx*5.34,sz*5.34
    box(vessel,f'corner_{i}',[x-.17,3.05,z-.17],[x+.17,10.48,z+.17],edge)

square(vessel,'reservoir',5.45,3,10.5,glass)
square(vessel,'shoulder',4.15,10.51,11.8,glass)
square(vessel,'neck',2.08,11.81,13.4,glass)
for index,(r,y) in enumerate([(5.45,10.5),(4.15,11.8),(2.08,13.36)]):
    for side in (-1,1):
        x=side*r
        box(vessel,f'rim_x_{index}_{side}',[x-.09,y-.19,-r],[x+.09,y+.01,r],edge)
        box(vessel,f'rim_z_{index}_{side}',[-r+.1,y-.19,x-.09],[r-.1,y+.01,x+.09],edge)
for i in range(1,5):
    y = 3.2 + i*1.4
    box(gauge,f'mark_{1000*i}',[-5.15,y-.1,-5.62],[-3.85 if i%2==0 else -4.25,y+.1,-5.46],gold)
for i,(x,y) in enumerate([(3.7,9.52),(3.25,9.07),(2.8,8.62)]):
    box(vessel,f'glint_{i}',[x,y,-5.49],[x+.44,y+.44,-5.46],edge)

square(cap,'collar',2.48,13.4,14.18,gold)
square(cap,'cork',1.85,14.18,16,wood,light)
for i,(x,y,w,t) in enumerate([(-1.6,14.26,.68,shade),(-.55,15.25,.48,light),(.6,14.75,.55,shade),(1.2,15.4,.62,light)]):
    box(cap,f'cork_grain_{i}',[x,y,-1.87],[x+w,y+.46,-1.851],t)

square(liquid,'body',5.02,3.2,6.7,vortex)
for i,(x,y,z,s) in enumerate([(-2.6,7.12,-2.8,.42),(-1.9,8.12,-2.45,.23),(.3,7.72,1.5,.38),
                              (2.9,6.98,-1.2,.26),(2.1,8.8,-1.5,.31),(-.6,6.99,2.7,.2)]):
    box(liquid,f'mote_{i}',[x,y,z],[x+s,y+s,z+s],glow if i%2==0 else foam)

plan = dict(name='Soul Flask', model_identifier='soulcatcherplus:soul_flask', model_format='free',
            target_size=dict(minecraft_blocks=[1,1,1],blockbench_units=[16,16,16]),
            texture_width=8, texture_height=8, textures=textures,cubes=cubes,
            groups=[dict(name=g,uuid=uid('group/'+g),origin=[0,0,0],children=v) for g,v in groups.items()])
model,warnings=bridge.convert(plan)
for tex in model['textures']:
    tex['source']='data:image/png;base64,'+base64.b64encode((root/tex['relative_path']).read_bytes()).decode()
for name,value in [('plan.json',plan),('soul_flask.bbmodel',model)]:
    (root/name).write_text(json.dumps(value,indent=2)+'\n',encoding='utf-8')
print(len(cubes), 'cuboids', warnings)
