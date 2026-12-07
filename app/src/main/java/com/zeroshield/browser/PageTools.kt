package com.zeroshield.browser

/** JavaScript tools injected into pages: reading mode and the element zapper. */
object PageTools {

    /** Reading mode: rebuild the page around its main article text, in place. */
    const val READER_JS = """
(function(){
  try {
    var art = document.querySelector('article') || document.querySelector('main');
    var best = art, bs = art ? art.innerText.length : 0;
    if (!art) {
      var ds = document.querySelectorAll('div,section');
      for (var i = 0; i < ds.length; i++) {
        var t = ds[i].innerText ? ds[i].innerText.length : 0;
        if (t < 200) continue;
        var links = ds[i].querySelectorAll('a').length;
        var score = t - Math.min(links * 60, t * 0.7);
        if (score > bs) { bs = score; best = ds[i]; }
      }
    }
    if (!best) return 'none';
    var c = best.cloneNode(true);
    c.querySelectorAll('script,style,iframe,form,button,nav,aside,footer,svg,noscript').forEach(function(n){ n.remove(); });
    var title = document.title || '';
    document.head.innerHTML = '<meta name="viewport" content="width=device-width, initial-scale=1">' +
      '<style>body{margin:0;background:#101418;color:#e8e8e8;font-family:Georgia,serif;}' +
      '.zs{max-width:680px;margin:0 auto;padding:30px 20px 70px;line-height:1.75;font-size:19px;}' +
      'img{max-width:100%;height:auto;border-radius:8px;}a{color:#7cc7ff;}' +
      'h1,h2,h3{font-family:Helvetica,Arial,sans-serif;line-height:1.3;}' +
      '.zsx{position:fixed;top:10px;right:12px;background:#e5484d;color:#fff;border:none;' +
      'padding:9px 15px;border-radius:999px;font-size:14px;z-index:99999;font-family:Helvetica,Arial,sans-serif;}</style>';
    document.body.innerHTML = '';
    var b = document.createElement('button');
    b.className = 'zsx'; b.textContent = '✕ Exit reader';
    b.onclick = function(){ location.reload(); };
    document.body.appendChild(b);
    var w = document.createElement('div'); w.className = 'zs';
    var h = document.createElement('h1'); h.textContent = title; w.appendChild(h);
    w.appendChild(c);
    document.body.appendChild(w);
    window.scrollTo(0, 0);
    return 'ok';
  } catch (e) { return 'err'; }
})()
"""

    /** Hide-anything: next tap hides that element for good on this site (via the ZS bridge). */
    const val ZAPPER_JS = """
(function(){
  if (window.__zsZapOn) return 'already';
  window.__zsZapOn = true;
  function sel(el){
    if (el.id) return '#' + CSS.escape(el.id);
    var p = [], n = el;
    while (n && n !== document.body && p.length < 6) {
      var s = n.tagName.toLowerCase();
      var par = n.parentElement;
      if (par) {
        var idx = Array.prototype.indexOf.call(par.children, n) + 1;
        s += ':nth-child(' + idx + ')';
      }
      p.unshift(s);
      n = par;
    }
    return p.join(' > ');
  }
  function handler(e){
    e.preventDefault(); e.stopPropagation();
    var t = e.target;
    var s = sel(t);
    t.style.setProperty('display', 'none', 'important');
    document.removeEventListener('click', handler, true);
    window.__zsZapOn = false;
    if (window.ZS) ZS.hide(location.hostname, s);
  }
  document.addEventListener('click', handler, true);
  return 'armed';
})()
"""

    /** Builds a script that hides the user's saved elements for a host. */
    fun hiddenRulesJs(selectors: List<String>): String {
        if (selectors.isEmpty()) return ""
        val css = selectors.joinToString(", ") { it.replace("\\", "\\\\").replace("'", "\\'") }
        return "(function(){try{var st=document.createElement('style');" +
            "st.textContent='$css {display:none !important;}';" +
            "(document.head||document.documentElement).appendChild(st);}catch(e){}})()"
    }
}
