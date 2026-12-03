from pathlib import Path
import html,re
root=Path(__file__).resolve().parents[1]
assets=root/'app/src/main/assets'
body=(assets/'manual_body.html').read_text()
toc=''.join('<li><a href="#'+i+'">'+title+'</a></li>' for i,title in re.findall(r'<section id="([^"]+)">\s*<h2>(.*?)</h2>',body,re.S))
appendix=''.join('<details><summary>'+p.name+'</summary><pre><code>'+html.escape(p.read_text())+'</code></pre></details>' for p in sorted((root/'app/src/main/java').rglob('*.java')))
css='body{background:#0b1423;color:#f1e6c8;font:17px/1.7 sans-serif;margin:0;padding:20px;overflow-wrap:anywhere}h1{font-size:29px}h2{font-size:23px;margin-top:32px}h3{font-size:19px}a{color:#8bd6b5}li{margin:8px 0}section{border-top:1px solid #304257;margin-top:24px}table{border-collapse:collapse;display:block;overflow:auto}td,th{border:1px solid #304257;padding:9px}pre{white-space:pre-wrap;font:12px/1.6 monospace;color:#d7e6e3}details{background:#142236;padding:12px;margin:10px 0;border-radius:10px}summary{cursor:pointer;font-weight:bold}code{color:#a5dec6}'
(assets/'manual.html').write_text('<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>AutoBash manual</title><style>'+css+'</style><body><h1>AutoBash manual</h1><p>Version 9.0 preview Beta 1 · build 31. Offline reference. Use Find above to search features, messages or source code.</p><nav><h2>Contents</h2><ol>'+toc+'</ol></nav>'+body+'<section id="source"><h2>Exact application source</h2>'+appendix+'</section></body></html>')
print('Manual:',len(appendix),'source characters; sections:',toc.count('<li>'))
