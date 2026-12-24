# Soul Flask | Concept 1

Open soul_flask.bbmodel in Blockbench. Textures are embedded. The model fits one Minecraft block (16 x 16 x 16 units), with the base at Y=0 and the cork ending at Y=16. The front faces north (-Z). The other sides repeat the glass and pedestal construction without the front scale and highlights.

The preview shows 2,500 of 5,000 souls. The four gold marks indicate increments of 1,000. For a future block model, translate X and Z by +8 and render the contents separately. Hide them when empty. Use a liquid surface at Y = 3.2 + 7 * stored / 5000.

## Planned gameplay

Right-click with a cage to transfer souls from the flask into the cage. Shift-right-click to reverse the transfer. Respect both capacities. Preserve the stored amount in the dropped item and restore it on placement. Show the amount and capacity in the item tooltip, e.g. “Души: 2 500 / 5 000”.

## Forge 1.20.1 export

Run `python modeling/soul-flask/export_forge.py .worktrees/forge-1.20.1/src/main/resources` from the develop checkout. The exporter reads plan.json and writes the shell, liquid model, materials and animated vortex strip. The editable preview uses a static half-fill. The game uses a separate 32-frame sprite and scales the liquid from its base according to the stored energy. The floating preview motes are omitted from the liquid mesh.
