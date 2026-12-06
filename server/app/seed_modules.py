"""Official working HCJ extension modules seeded automatically into store_modules."""
import base64
import json
from app.database import SessionLocal
from app.models.module_store import StoreModule
from app.models.user import User


def _encode_hcj_plugin(plugin_id: str, name: str, version: str, description: str, page_js: str, panel_html: str) -> str:
    doc = f'<script type="hcj/page">\n{page_js.strip()}\n</script>\n{panel_html.strip()}'
    payload = {
        "id": plugin_id,
        "name": name,
        "version": version,
        "description": description,
        "author": "Creative Mind Studios",
        "kind": "HCJ",
        "files": {
            "plugin.html": doc,
        },
    }
    raw = json.dumps(payload, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
    return "WTA_PLUGIN_V1:" + base64.b64encode(raw).decode("ascii")


OFFICIAL_MODULES = [
    {
        "identifier": "wta_official_dark_mode_v1",
        "name": "Smart Dark Mode Reader",
        "description": "Applies adaptive midnight dark theme across any webpage while preserving images, videos, canvas elements, and brand photos.",
        "icon": "moon",
        "category": "UI_ENHANCE",
        "tags": "dark mode,theme,night,eye care,ui",
        "version_name": "1.2.0",
        "version_code": 120,
        "downloads": 1240,
        "like_count": 318,
        "rating": 4.9,
        "rating_count": 64,
        "is_featured": True,
        "page_js": """
(function(){
  const KEY='wta_dark_mode_on';
  const ID='wta-smart-dark-css';
  function apply(on){
    let st=document.getElementById(ID);
    if(on){
      if(!st){
        st=document.createElement('style');
        st.id=ID;
        st.textContent='html{filter:invert(0.92) hue-rotate(180deg)!important;background:#111!important;}img,video,picture,canvas,svg[class*="logo"],[style*="background-image"]{filter:invert(1) hue-rotate(180deg)!important;}';
        (document.head||document.documentElement).appendChild(st);
      }
    } else if(st){ st.remove(); }
    localStorage.setItem(KEY, on?'1':'0');
  }
  window.__wtaToggleDark = function(){ const cur = localStorage.getItem(KEY)!=='0'; apply(!cur); return !cur; };
  if(localStorage.getItem(KEY)!=='0'){ apply(true); }
})();
""",
        "panel_html": """
<div style="font-family:system-ui;padding:16px;background:#0e0d20;color:#eef2ff;border-radius:12px;">
  <h3 style="margin:0 0 8px">Smart Dark Mode Reader</h3>
  <p style="margin:0 0 12px;opacity:.8;font-size:13px">Invert light web pages cleanly while keeping photos & videos natural.</p>
  <button onclick="if(window.__wtaToggleDark)window.__wtaToggleDark()" style="padding:10px 16px;border:none;border-radius:10px;background:#00d4ff;color:#091020;font-weight:700;cursor:pointer;">Toggle Dark Mode</button>
</div>
""",
    },
    {
        "identifier": "wta_official_ad_popup_shield_v1",
        "name": "Clean Ad & Popup Shield",
        "description": "Removes intrusive floating ad banners, sponsored boxes, sticky backdrops, and unlocks blocked scroll locks dynamically.",
        "icon": "shield",
        "category": "AD_BLOCK",
        "tags": "adblock,popup,clean,banner,overlay",
        "version_name": "1.3.1",
        "version_code": 131,
        "downloads": 1890,
        "like_count": 492,
        "rating": 4.9,
        "rating_count": 91,
        "is_featured": True,
        "page_js": """
(function(){
  const css='[id*="google_ads"],[class*="adsbygoogle"],[class*="ad-banner"],[class*="sponsored-card"],div[class*="popup-overlay"],div[class*="modal-backdrop"]{display:none!important;visibility:hidden!important;}html,body{overflow:auto!important;}';
  const st=document.createElement('style');
  st.textContent=css;
  (document.head||document.documentElement).appendChild(st);
  const clean=function(){
    document.querySelectorAll('ins.adsbygoogle,iframe[src*="doubleclick"],iframe[src*="googlesyndication"]').forEach(function(el){ el.remove(); });
  };
  clean();
  new MutationObserver(clean).observe(document.documentElement,{childList:true,subtree:true});
})();
""",
        "panel_html": """
<div style="font-family:system-ui;padding:16px;background:#0e0d20;color:#eef2ff;border-radius:12px;">
  <h3 style="margin:0 0 8px">Clean Ad & Popup Shield</h3>
  <p style="margin:0;opacity:.8;font-size:13px">Active protection stripping ad frames, banners, and scroll locks in real time.</p>
</div>
""",
    },
    {
        "identifier": "wta_official_video_speed_pip_v1",
        "name": "Video Speed & PiP Controller",
        "description": "Controls HTML5 video playback speed from 0.75x to 2.5x and launches Picture-in-Picture mode on supported streams.",
        "icon": "play",
        "category": "MEDIA",
        "tags": "video,speed,pip,player,media",
        "version_name": "1.1.0",
        "version_code": 110,
        "downloads": 980,
        "like_count": 245,
        "rating": 4.8,
        "rating_count": 48,
        "is_featured": True,
        "page_js": """
(function(){
  window.__wtaSetVideoSpeed=function(rate){
    document.querySelectorAll('video').forEach(function(v){ v.playbackRate=rate; });
  };
  window.__wtaEnterPiP=function(){
    const v=document.querySelector('video');
    if(v && document.pictureInPictureEnabled){ v.requestPictureInPicture().catch(function(){}); }
  };
})();
""",
        "panel_html": """
<div style="font-family:system-ui;padding:16px;background:#0e0d20;color:#eef2ff;border-radius:12px;">
  <h3 style="margin:0 0 10px">Video Speed & PiP</h3>
  <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:10px;">
    <button onclick="window.__wtaSetVideoSpeed(0.75)" style="padding:8px 12px;border-radius:8px;border:1px solid #334;background:#1b1938;color:#fff;">0.75x</button>
    <button onclick="window.__wtaSetVideoSpeed(1.0)" style="padding:8px 12px;border-radius:8px;border:1px solid #334;background:#1b1938;color:#fff;">1.0x</button>
    <button onclick="window.__wtaSetVideoSpeed(1.5)" style="padding:8px 12px;border-radius:8px;border:1px solid #334;background:#1b1938;color:#fff;">1.5x</button>
    <button onclick="window.__wtaSetVideoSpeed(2.0)" style="padding:8px 12px;border-radius:8px;border:1px solid #334;background:#1b1938;color:#fff;">2.0x</button>
  </div>
  <button onclick="window.__wtaEnterPiP()" style="padding:10px 14px;border:none;border-radius:10px;background:#00d4ff;color:#091020;font-weight:700;">Picture-in-Picture</button>
</div>
""",
    },
    {
        "identifier": "wta_official_copy_unlock_v1",
        "name": "Text Select & Copy Unlocker",
        "description": "Restores text selection, clipboard copy, context menu, and pinch-to-zoom on websites that disable copying.",
        "icon": "copy",
        "category": "TOOLS",
        "tags": "copy,select,text,unlock,utility",
        "version_name": "1.0.4",
        "version_code": 104,
        "downloads": 1410,
        "like_count": 367,
        "rating": 4.9,
        "rating_count": 72,
        "is_featured": False,
        "page_js": """
(function(){
  const st=document.createElement('style');
  st.textContent='*,*::before,*::after{-webkit-user-select:text!important;user-select:text!important;-webkit-touch-callout:default!important;}';
  (document.head||document.documentElement).appendChild(st);
  ['copy','cut','paste','selectstart','contextmenu','dragstart'].forEach(function(evt){
    window.addEventListener(evt,function(e){ e.stopPropagation(); },true);
  });
})();
""",
        "panel_html": """
<div style="font-family:system-ui;padding:16px;background:#0e0d20;color:#eef2ff;border-radius:12px;">
  <h3 style="margin:0 0 8px">Text Select & Copy Unlocker</h3>
  <p style="margin:0;opacity:.8;font-size:13px">Selection and copy restrictions are bypassed automatically on all pages.</p>
</div>
""",
    },
    {
        "identifier": "wta_official_cookie_guard_v1",
        "name": "Cookie Banner Auto-Dismiss",
        "description": "Automatically hides annoying GDPR/cookie consent popups and removes backdrop blur overlays for cleaner browsing.",
        "icon": "privacy",
        "category": "PRIVACY",
        "tags": "cookie,privacy,gdpr,clean,tracker",
        "version_name": "1.1.2",
        "version_code": 112,
        "downloads": 860,
        "like_count": 204,
        "rating": 4.7,
        "rating_count": 39,
        "is_featured": False,
        "page_js": """
(function(){
  const sel='[id*="onetrust"],[id*="CybotCookiebot"],[class*="cookie-banner"],[class*="cookie-consent"],[aria-label*="cookie" i]';
  const st=document.createElement('style');
  st.textContent=sel+'{display:none!important;}html,body{overflow:auto!important;}';
  (document.head||document.documentElement).appendChild(st);
  function dismiss(){
    document.querySelectorAll('button,a').forEach(function(b){
      const t=(b.innerText||'').trim().toLowerCase();
      if(t==='reject all'||t==='decline'||t==='necessary only'){ try{b.click();}catch(e){} }
    });
  }
  setTimeout(dismiss, 800);
})();
""",
        "panel_html": """
<div style="font-family:system-ui;padding:16px;background:#0e0d20;color:#eef2ff;border-radius:12px;">
  <h3 style="margin:0 0 8px">Cookie Banner Guard</h3>
  <p style="margin:0;opacity:.8;font-size:13px">Cookie overlays are hidden and reject-nonessential actions are automated.</p>
</div>
""",
    },
    {
        "identifier": "wta_official_auto_scroll_reader_v1",
        "name": "Auto-Scroll & Reading Bar",
        "description": "Adds a smooth top reading progress bar and hands-free adjustable auto-scrolling for articles, docs, and novels.",
        "icon": "book",
        "category": "UI_ENHANCE",
        "tags": "scroll,reader,articles,progress,reading",
        "version_name": "1.0.5",
        "version_code": 105,
        "downloads": 740,
        "like_count": 189,
        "rating": 4.8,
        "rating_count": 31,
        "is_featured": False,
        "page_js": """
(function(){
  const bar=document.createElement('div');
  bar.style.cssText='position:fixed;top:0;left:0;height:3px;width:0;background:linear-gradient(90deg,#6334c5,#00d4ff);z-index:2147483647;transition:width .1s;';
  (document.body||document.documentElement).appendChild(bar);
  window.addEventListener('scroll',function(){
    const h=document.documentElement.scrollHeight-window.innerHeight;
    bar.style.width=(h>0?(window.scrollY/h*100):0)+'%';
  },{passive:true});
  let timer=null;
  window.__wtaToggleAutoScroll=function(px){
    if(timer){ clearInterval(timer); timer=null; return false; }
    timer=setInterval(function(){ window.scrollBy(0,px||2); },30);
    return true;
  };
})();
""",
        "panel_html": """
<div style="font-family:system-ui;padding:16px;background:#0e0d20;color:#eef2ff;border-radius:12px;">
  <h3 style="margin:0 0 8px">Auto-Scroll & Reading Bar</h3>
  <p style="margin:0 0 12px;opacity:.8;font-size:13px">Top reading progress indicator + hands-free continuous scroll.</p>
  <button onclick="if(window.__wtaToggleAutoScroll)window.__wtaToggleAutoScroll(2)" style="padding:10px 16px;border:none;border-radius:10px;background:#00d4ff;color:#091020;font-weight:700;cursor:pointer;">Start / Pause Auto-Scroll</button>
</div>
""",
    },
]


def seed_official_store_modules():
    db = SessionLocal()
    try:
        admin = db.query(User).filter(User.is_admin == True).first()
        if not admin:
            admin = db.query(User).first()
        if not admin:
            return
        inserted = 0
        for item in OFFICIAL_MODULES:
            existing = db.query(StoreModule).filter(
                StoreModule.identifier == item["identifier"]
            ).first()
            share_code = _encode_hcj_plugin(
                item["identifier"],
                item["name"],
                item["version_name"],
                item["description"],
                item["page_js"],
                item["panel_html"],
            )
            if not existing:
                mod = StoreModule(
                    module_type="extension",
                    name=item["name"],
                    identifier=item["identifier"],
                    description=item["description"],
                    icon=item["icon"],
                    category=item["category"],
                    tags=item["tags"],
                    version_name=item["version_name"],
                    version_code=item["version_code"],
                    author_id=admin.id,
                    is_active=True,
                    is_approved=True,
                    is_featured=item["is_featured"],
                    is_verified=True,
                    share_code=share_code,
                    downloads=item["downloads"],
                    like_count=item["like_count"],
                    rating=item["rating"],
                    rating_count=item["rating_count"],
                )
                db.add(mod)
                inserted += 1
            else:
                existing.share_code = share_code
                existing.is_active = True
                existing.is_approved = True
        db.commit()
        if inserted:
            print(f"Seeded {inserted} official Market extension modules.")
    except Exception as e:
        print(f"Error seeding official store modules: {e}")
    finally:
        db.close()
