import qrcode
from PIL import Image,ImageFilter
from pathlib import Path
d=Path('build/fixtures')
d.mkdir(exist_ok=True)
a='e3b5f8a07ad76d5564b14059ddd37c71eb4ac08fb52e1271'
for mode,addr in [('mac',a),('upper',a.upper()),('uri','warthog:'+a)]:
 qr=qrcode.make(addr,box_size=4).get_image().convert('RGB')
 for n in [85,112,148,232,520]:
  for blur in [0,1]:
   im=Image.new('RGB',(1080,1920),'#202020')
   im.paste(qr.resize((n,n),Image.Resampling.LANCZOS),(215,356))
   if blur:im=im.filter(ImageFilter.GaussianBlur(1))
   im.save(d/f'{mode}-{n}-{blur}.png')
