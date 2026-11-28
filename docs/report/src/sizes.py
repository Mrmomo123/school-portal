"""Record pixel sizes of all figures (used for scaling in the document)."""
import glob, json, os
from PIL import Image
FIG = '../figures'
sizes = {}
for f in sorted(glob.glob(FIG + '/*.png') + glob.glob(FIG + '/ui/*.jpg')):
    if os.path.basename(f).startswith('_'): continue
    im = Image.open(f); sizes[os.path.relpath(f, FIG)] = [im.width, im.height]
json.dump(sizes, open('sizes.json', 'w'))
print(len(sizes), 'figures')
