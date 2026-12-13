package com.gv.scpreader

import org.json.JSONObject

data class Palette(
    val name: String,
    val bg: String,
    val surface: String,
    val surfaceHi: String,
    val text: String,
    val muted: String,
    val link: String,
    val accent: String,
    val border: String,
    val imageFilter: String,
)

/** Builds the CSS/JS that turns a wikidot page into a clean night-mode reader. */
object ReaderStyle {
    val PALETTES = listOf(
        Palette("Dim", "#121214", "#1B1B1F", "#26262B", "#D4D4D4", "#8C8C94", "#8AB4F8", "#E57368", "#2E2E35",
            "brightness(.82) contrast(1.05)"),
        Palette("AMOLED", "#000000", "#0C0C0C", "#181818", "#BDBDBD", "#737373", "#7FA7E0", "#D05A4F", "#202020",
            "brightness(.7) contrast(1.05)"),
        Palette("Sepia night", "#17130E", "#221C14", "#2E261B", "#D8C7A3", "#9A8A6C", "#E2A35B", "#D9874A", "#3A3022",
            "brightness(.75) sepia(.35)"),
        // Pure red on black preserves dark adaptation — reading in bed with the lights off.
        Palette("Red light", "#000000", "#0A0000", "#160303", "#D23C3C", "#842626", "#FF6B5B", "#FF4433", "#3A0D0D",
            "grayscale(1) brightness(.55) sepia(1) hue-rotate(-50deg) saturate(5)"),
        // Foundation terminal.
        Palette("Terminal", "#020A04", "#06140A", "#0B2012", "#4FE07A", "#2E8A4A", "#9CFFB8", "#7DFF9E", "#123A1E",
            "grayscale(1) brightness(.6) sepia(1) hue-rotate(70deg) saturate(3)"),
    )

    val FONTS = listOf(
        "Sans" to "system-ui, Roboto, 'Noto Sans', sans-serif",
        "Serif" to "'Noto Serif', 'Droid Serif', Georgia, serif",
        "Mono" to "'Droid Sans Mono', 'Cutive Mono', monospace",
    )

    /** Theme index of the user's own colours (right after the built-in palettes). */
    val CUSTOM = PALETTES.size

    fun palette(p: Prefs) =
        if (p.theme == CUSTOM) custom(p.customBg, p.customText, p.customLink, p.customAccent)
        else PALETTES.getOrElse(p.theme) { PALETTES[0] }

    /** A palette from four picked colours; the in-between shades are mixed from background and text. */
    fun custom(bg: Int, text: Int, link: Int, accent: Int): Palette {
        fun mix(f: Float) = hex(blend(bg, text, f))
        return Palette("Custom", hex(bg), mix(.06f), mix(.12f), hex(text), mix(.55f), hex(link), hex(accent), mix(.18f),
            if (isLight(bg)) "none" else "brightness(.82) contrast(1.05)")
    }

    fun hex(c: Int) = "#%06X".format(c and 0xFFFFFF)

    /** Perceived brightness above half: dark icons/text belong on it. */
    fun isLight(c: Int) = (0.299 * (c shr 16 and 255) + 0.587 * (c shr 8 and 255) + 0.114 * (c and 255)) / 255 > 0.5

    private fun blend(a: Int, b: Int, f: Float): Int {
        fun ch(shift: Int) = ((a shr shift and 255) * (1 - f) + (b shr shift and 255) * f).toInt() shl shift
        return (0xFF shl 24) or ch(16) or ch(8) or ch(0)
    }

    fun css(p: Prefs) = css(palette(p), p.font, p.lineHeight, p.dimImages, p.strictDark, p.textZoom)

    fun css(
        theme: Int, fontIndex: Int, lineHeight: Float, dimImages: Boolean, strictDark: Boolean,
        zoomPercent: Int = 100,
    ) = css(PALETTES.getOrElse(theme) { PALETTES[0] }, fontIndex, lineHeight, dimImages, strictDark, zoomPercent)

    /**
     * [zoomPercent] scales the article like page zoom (text, spacing and boxes together).
     * WebView's own textZoom only scales fonts, so pages with pixel-sized line heights or
     * boxes (e.g. the SCP classification headers) end up with overlapping text.
     */
    fun css(
        c: Palette, fontIndex: Int, lineHeight: Float, dimImages: Boolean, strictDark: Boolean,
        zoomPercent: Int = 100,
    ): String {
        val font = FONTS.getOrElse(fontIndex) { FONTS[0] }.second
        val lh = "%.2f".format(java.util.Locale.US, lineHeight)
        val img = if (dimImages) "filter:${c.imageFilter}!important;" else ""
        val pc = "html body #page-content"
        val tbl = "html body #main-content #page-content .gv-table-scroll table"
        val fit = "html body #main-content #page-content .gv-table-scroll.gv-fit table"
        val strict = if (!strictDark) "" else """
            #page-content *:not(a):not(img){color:${c.text}!important;background-color:transparent!important;
              border-color:${c.border}!important;text-shadow:none!important;box-shadow:none!important}
            /* Background pictures behind text go (often white paper); empty boxes keep theirs, they're icons. */
            #page-content [style*="background-image"]:not(:empty){background-image:none!important}
        """
        return """
            html,body{background:${c.bg}!important;color:${c.text}!important}
            body{margin:0!important;padding:0!important;min-width:0!important}
            #header,#top-bar,.mobile-top-bar,#side-bar,#footer,#footer-bar,#license-area,.licensebox,
            #page-options-container,#page-options-bottom,#page-options-bottom-tips,#page-options-area-bottom,
            #page-info,#page-info-break,#action-area-top,.page-rate-widget-box,.rate-box-with-credit-button,
            .creditRate,.credit-rate,#login-status,#search-top-box,#consent-box,.scpnet-interwiki-wrapper,
            .ios-cache-issue-notification,.wd-adunit,[id^="nitropay"],[class*="nitro"],
            iframe[src*="nitropay"],#ncmp__tool,#back-to-top-button,.mobile-only-banner{display:none!important}
            #container-wrap-wrap,#container-wrap,#container,#content-wrap,#main-content,#skrollr-body{
              width:auto!important;max-width:none!important;min-width:0!important;margin:0!important;padding:0!important;
              float:none!important;background:${c.bg}!important;border:0!important;box-shadow:none!important;
              position:static!important}
            #main-content{padding:14px 18px 40px!important}
            /* --gv-norm (set by script) evens out themes' different base text sizes between articles. */
            #main-content>*{zoom:calc(${zoomPercent / 100.0} * var(--gv-norm, 1))}
            /* Classification headers (anom-bar, baseHeading) are fixed designs: keep their natural size and wrapping. */
            html body #page-content .anom-bar-container,html body #page-content .baseHeading,
            html body #page-content .acs-extra,html body #page-content .gv-fixed-design{
              zoom:calc(1 / (${zoomPercent / 100.0} * var(--gv-norm, 1)))}
            html body #page-content .gv-fixed-design .gv-fixed-design{zoom:1}
            /* Wikidot's tab styles say zoom:inherit (an old IE hack); with our text zoom each tab layer
               would multiply it again (SCP-6196: 1.4 x 1.4 x 1.4). Tabs take the article's zoom once. */
            html body #page-content .yui-navset,
            html body #page-content .yui-navset *:not(.anom-bar-container):not(.baseHeading):not(.acs-extra):not(.gv-fixed-design){zoom:1!important}
            html body #page-content .yui-navset .yui-nav li,html body #page-content .yui-navset .yui-nav li *{white-space:normal!important}
            html body #page-content .anom-bar-container,html body #page-content .anom-bar-container *,
            html body #page-content .baseHeading,html body #page-content .baseHeading *,
            html body #page-content .gv-fixed-design,html body #page-content .gv-fixed-design *{
              overflow-wrap:normal!important;word-break:normal!important}
            /* The header's extra rows (assigned site, MTF...) are one clipped line each; let long values wrap. */
            html body #page-content .acs-extra *{white-space:normal!important}
            html body #page-content .acs-extra>*{overflow:visible!important;height:auto!important}
            html,body{overflow-x:hidden!important}
            #extra-div-1,#extra-div-2,#extra-div-3,#extra-div-4,#extra-div-5,#extra-div-6,
            #container-wrap::before,#container-wrap::after,#content-wrap::before,#content-wrap::after,
            #main-content::before,#main-content::after,#container::before,#container::after{display:none!important}
            #page-content *:not(table):not(thead):not(tbody):not(tr):not(td):not(th){max-width:100%!important}
            /* Designed cards keep the author's box sizing, or their fixed-width parts no longer fit. */
            #page-content *:not(table):not(thead):not(tbody):not(tr):not(td):not(th):not(.gv-fixed-design *){box-sizing:border-box}
            .page-tags a[href*="/tag/_"]{display:none!important}
            $strict
            #page-title{color:${c.accent}!important;font-family:$font!important;font-size:1.65em!important;
              font-weight:600!important;border:0!important;margin:.2em 0 .7em!important;padding:0!important}
            $pc{font-family:$font!important;color:${c.text}!important;font-size:1em!important;line-height:$lh!important;
              word-wrap:break-word;overflow-wrap:anywhere}
            $pc p:not(.anom-bar-container *):not(.baseHeading *),$pc li{line-height:$lh!important}
            $pc h1,$pc h2,$pc h3,$pc h4,$pc h5,$pc h6{color:${c.accent}!important;font-family:$font!important;line-height:1.3!important}
            $pc a,$pc a:visited,$pc a span{color:${c.link}!important}
            $pc a.newpage{color:${c.muted}!important}
            $pc .danger-diamond a,$pc .danger-diamond a span{color:transparent!important}
            $pc img{max-width:100%!important;height:auto!important;$img}
            $pc .scp-image-block{float:none!important;margin:1em auto!important;max-width:100%!important;
              background:${c.surface}!important;border:1px solid ${c.border}!important;box-shadow:none!important}
            $pc .scp-image-block img{width:100%!important}
            $pc .scp-image-caption{width:auto!important;background:${c.surface}!important;color:${c.muted}!important;border:0!important}
            $pc blockquote,$pc .blockquote,$pc pre,$pc .code,$pc .warning-box{
              background:${c.surface}!important;border:1px solid ${c.border}!important;border-left:3px solid ${c.accent}!important;
              color:${c.text}!important;margin-left:0!important;margin-right:0!important;border-radius:4px}
            $pc pre,$pc .code,$pc .code *{white-space:pre-wrap!important;word-break:break-word!important;font-size:.9em}
            $pc table{border-collapse:collapse}
            $pc .gv-table-scroll{display:block;width:100%;overflow-x:auto;overflow-y:hidden;margin:1em 0;padding:0!important}
            $tbl{display:table!important;width:max-content!important;min-width:100%!important;max-width:none!important;
              margin:0!important;float:none!important;overflow-wrap:normal!important;word-break:normal!important}
            $tbl td,$tbl th{min-width:0!important;max-width:20em!important;padding:6px 10px!important;vertical-align:top;
              white-space:normal!important;overflow-wrap:break-word!important;word-break:normal!important}
            $tbl td *:not(img),$tbl th *:not(img){max-width:none!important}
            $fit{width:100%!important;table-layout:fixed!important}
            $fit td,$fit th{max-width:none!important}
            $fit td *:not(img),$fit th *:not(img){max-width:100%!important}
            $pc td,$pc th{border-color:${c.border}!important}
            $pc th{background:${c.surface}!important}
            $pc hr{border:0!important;border-top:1px solid ${c.border}!important;background:none!important;height:0!important}
            $pc .collapsible-block-link{color:${c.link}!important;font-weight:600}
            $pc .yui-navset .yui-nav{border-color:${c.border}!important}
            $pc .yui-navset .yui-nav li a,$pc .yui-navset .yui-nav li a em{background:${c.surface}!important;color:${c.muted}!important;border-color:${c.border}!important}
            $pc .yui-navset .yui-nav .selected a,$pc .yui-navset .yui-nav .selected a em{background:${c.surfaceHi}!important;color:${c.accent}!important}
            $pc .yui-navset .yui-content{background:transparent!important;border-color:${c.border}!important}
            $pc .footnotes-footer,$pc .footnote-footer{color:${c.muted}!important}
            .page-tags{margin-top:2em!important;border-top:1px solid ${c.border};padding-top:1em}
            /* Tags: themes give them fixed sizes and coloured arrow shapes; keep them small chips in our colours. */
            html body #main-content .page-tags span a,html body #main-content .page-tags a{display:inline-block!important;
              padding:2px 9px!important;margin:3px 2px!important;border:1px solid ${c.border}!important;border-radius:12px!important;
              color:${c.muted}!important;font-size:11px!important;line-height:1.5!important;text-decoration:none!important;
              background:${c.surface}!important;box-shadow:none!important;clip-path:none!important;height:auto!important;width:auto!important}
            html body #main-content .page-tags a::before,html body #main-content .page-tags a::after{display:none!important}
            html body #main-content .page-tags a[href*="/tag/_"]{display:none!important}
            .footer-wikiwalk-nav{text-align:center;color:${c.muted}!important;margin:1.5em 0}
            .footer-wikiwalk-nav a{color:${c.link}!important}
            .odialog-container,.owindow{background:${c.surface}!important;color:${c.text}!important}
            ::selection{background:${c.accent};color:${c.bg}}
            /* Content-warning covers (e.g. SCP-7038's adult warning) float over the whole article until
               "Continue"; force dark must not make them see-through. */
            html body #page-content .modal-wrapper .unfolded{background:${c.bg}!important}
            $pc .gv-redact{background:#000!important;color:#000!important;border-radius:2px;cursor:pointer}
            $pc .gv-redact.gv-shown{background:${c.surfaceHi}!important;color:${c.accent}!important}
            html body #main-content #gv-next{display:block;margin:2.5em 0 1em;padding:16px 18px;border:1px solid ${c.border}!important;
              border-radius:12px;background:${c.surface}!important;text-decoration:none!important;font-family:$font}
            html body #main-content #gv-next small{display:block;color:${c.muted}!important;font-size:.75em;letter-spacing:.08em;text-transform:uppercase}
            html body #main-content #gv-next b{display:block;color:${c.accent}!important;font-size:1.1em;margin-top:4px}
            html body #main-content #gv-next span{display:block;color:${c.text}!important;font-size:.95em}
        """.trimIndent().replace(Regex("\\s*\n\\s*"), "\n")
    }

    // Android WebView blocks http:// media on https:// pages, and older articles link images that way,
    // in tags and in CSS (e.g. SCP-7016's classification icons). Rewrite them to https://.
    private const val UPGRADE_MEDIA_JS = """
        [].forEach.call(document.querySelectorAll('img[src^="http:"],source[src^="http:"],video[src^="http:"],audio[src^="http:"]'), function(e){
          e.src = e.getAttribute('src').replace(/^http:/, 'https:');
        });
        var fixUrl = function(v){ return v.replace(/url\((["']?)http:/g, 'url(${'$'}1https:'); };
        [].forEach.call(document.querySelectorAll('[style*="http:"]'), function(e){
          e.setAttribute('style', fixUrl(e.getAttribute('style')));
        });
        var fixRules = function(rules){
          [].forEach.call(rules, function(r){
            if (r.cssRules) fixRules(r.cssRules);
            var st = r.style;
            if (!st || st.cssText.indexOf('http:') < 0) return;
            for (var i = 0; i < st.length; i++) {
              var p = st[i], v = st.getPropertyValue(p);
              if (v.indexOf('http:') >= 0) st.setProperty(p, fixUrl(v), st.getPropertyPriority(p));
            }
          });
        };
        // Cross-origin sheets can't be read; those are skipped.
        [].forEach.call(document.styleSheets, function(s){ try { fixRules(s.cssRules); } catch (e) {} });
    """

    /**
     * Runs at document start (before the page paints) in every frame, so there's no white flash.
     * Exposes window.__gvApply(css) to restyle live when settings change.
     * [tapZonePercent] is the width of each page-turn tap area; 0 disables tap paging.
     */
    fun documentStartJs(css: String, tapZonePercent: Int = 0) = """
        (function(){
          var css = ${JSONObject.quote(css)};
          window.__gvTapZone = $tapZonePercent;
          // Tap paging: a plain tap near the left/right edge scrolls a screen back/forward.
          // Taps on anything interactive (links, collapsibles, tabs, redactions...) behave as usual.
          if (window === window.top && !window.__gvTapBound) {
            window.__gvTapBound = true;
            document.addEventListener('click', function(ev){
              var z = window.__gvTapZone;
              if (!z || ev.defaultPrevented || ev.button) return;
              if (window.getSelection && String(window.getSelection())) return;
              var t = ev.target;
              if (t.nodeType !== 1) t = t.parentElement;
              if (!t) return;
              // The full-width "Continue reading" card only opens from its middle; its edges turn pages.
              var hit = t.closest('a,button,input,select,textarea,label,summary,video,audio,iframe,[onclick],' +
                  '[role=button],[tabindex],.collapsible-block-link,.yui-nav,.gv-redact');
              var card = t.closest('#gv-next');
              if (hit && hit !== card) return;
              if (!card && getComputedStyle(t).cursor === 'pointer') return;
              var x = ev.clientX / window.innerWidth, edge = z / 100;
              var dir = x < edge ? -1 : (x > 1 - edge ? 1 : 0);
              if (!dir) return;
              ev.preventDefault();
              window.scrollBy({top: dir * window.innerHeight * 0.88, behavior: 'smooth'});
            });
          }
          // Themes set different base text sizes (SCP-7038 ~11.7px, SCP-173 15.2px). Scale the article so
          // body text always starts from the default theme's 15.2px; kept within 0.75x..1.5x.
          function normalize(){
            var pc = document.getElementById('page-content'); if (!pc) return;
            var base = parseFloat(getComputedStyle(pc).fontSize); if (!base) return;
            var n = Math.min(1.5, Math.max(0.75, 15.2 / base)).toFixed(3);
            if (document.documentElement.style.getPropertyValue('--gv-norm') !== n)
              document.documentElement.style.setProperty('--gv-norm', n);
          }
          function apply(){
            normalize();
            var s = document.getElementById('gv-reader-css');
            if (!s) { s = document.createElement('style'); s.id = 'gv-reader-css'; }
            // Same text again would still make the browser re-parse it and restyle the whole page.
            if (s.textContent !== css) s.textContent = css;
            // Re-append so we stay last in the cascade, after the page's own theme CSS.
            var parent = document.body || document.head || document.documentElement;
            if (parent && (s.parentNode !== parent || s.nextSibling)) parent.appendChild(s);
          }
          window.__gvApply = function(c){ css = c; apply(); };
          // Fixes for designed pages at other text sizes and widths. One read pass over the article,
          // then all the writes, so the page is laid out once instead of once per element.
          // True if some word of 4+ letters inside [el] is broken across two lines (not at a hyphen).
          function splitWord(el){
            var w = document.createTreeWalker(el, NodeFilter.SHOW_TEXT), n, seen = 0, r = document.createRange();
            while ((n = w.nextNode()) && seen < 300) {
              var re = /[^\s\-\u2010-\u2014\/]{4,}/g, m; // breaking at a hyphen or slash is normal
              while ((m = re.exec(n.data)) && seen++ < 300) {
                r.setStart(n, m.index); r.setEnd(n, m.index + m[0].length);
                var q = r.getClientRects();
                if (q.length > 1 && q[1].top > q[0].top + 1) return true;
              }
            }
            return false;
          }
          // Same check for labels drawn by CSS (::before/::after content, e.g. SCP-7006's module cards),
          // measuring the longest word with the label's own font against the line it sits on.
          var measure = document.createElement('canvas').getContext('2d');
          function pseudoSplit(el){
            var all = el.querySelectorAll('*');
            for (var i = 0; i < all.length && i < 200; i++) {
              for (var k = 0; k < 2; k++) {
                var ps = getComputedStyle(all[i], k ? '::after' : '::before'), c = ps.content;
                if (!c || c.charAt(0) !== '"') continue;
                var word = c.slice(1, -1).split(/\s+/).sort(function(a, b){ return b.length - a.length; })[0];
                if (!word || word.length < 4) continue;
                measure.font = ps.fontWeight + ' ' + ps.fontSize + ' ' + ps.fontFamily;
                var line = all[i];
                while (line.parentElement && getComputedStyle(line).display === 'inline') line = line.parentElement;
                if (measure.measureText(word).width * (all[i].currentCSSZoom || 1) > line.getBoundingClientRect().width + 1) return true;
              }
            }
            return false;
          }
          window.__gvRelax = function(){
            var pc = document.getElementById('page-content'); if (!pc) return;
            // Undo the last run first, so a box grown at a bigger text size doesn't stay that tall.
            [].forEach.call(pc.querySelectorAll('[data-gv-grown]'), function(e){
              e.style.removeProperty('min-height'); e.style.removeProperty('height'); e.removeAttribute('data-gv-grown');
            });
            [].forEach.call(pc.querySelectorAll('[data-gv-fit]'), function(e){
              e.style.removeProperty('zoom'); e.removeAttribute('data-gv-fit');
            });
            var grow = [], fixed = [], spaced = [], narrow = [], wrap = [];
            [].forEach.call(pc.querySelectorAll('*'), function(e){
              var cs = getComputedStyle(e);
              // Side-by-side columns in a row that may not wrap get too thin for their words at bigger text
              // (SCP-7006's two lists broke letter by letter). If a word in a column is actually split
              // across lines, let the row wrap so the columns stack.
              if (/flex$/.test(cs.display) && cs.flexDirection === 'row' && cs.flexWrap === 'nowrap' &&
                  e.children.length > 1 && !e.closest('.anom-bar-container, .baseHeading, .acs-extra, .gv-fixed-design, .yui-nav') &&
                  splitWord(e)) wrap.push(e);
              // A short designed card (cells in a flex/grid box, e.g. SCP-7006's item header) whose words
              // split at this size only works at its natural size, like the classification headers.
              else if (/(flex|grid)$/.test(cs.display) && e.textContent.length < 150 &&
                  !e.closest('.anom-bar-container, .baseHeading, .acs-extra, .gv-fixed-design, .yui-nav, .footnote-footer, .footnotes-footer') &&
                  (splitWord(e) || pseudoSplit(e))) fixed.push(e);
              // Same for a small framed button-like box (SCP-7006's "Proceed"): short text, a border or
              // background picture, and its word split.
              else if (cs.display === 'block' && e.textContent.trim().length < 40 &&
                  (parseFloat(cs.borderLeftWidth) > 0 || cs.backgroundImage !== 'none') &&
                  !e.closest('.anom-bar-container, .baseHeading, .acs-extra, .gv-fixed-design, .yui-nav, .footnote-footer, .footnotes-footer') &&
                  splitWord(e)) fixed.push(e);
              // A box as wide as its column plus side margins sticks out past the screen (SCP-7030's
              // chat bubbles: width 570px + 40px margin). Take the margins off its maximum width.
              var m = parseFloat(cs.marginLeft) + parseFloat(cs.marginRight);
              if (m > 0 && cs.display === 'block' && e.parentElement &&
                  e.getBoundingClientRect().right > e.parentElement.getBoundingClientRect().right + 1 &&
                  !e.closest('.gv-table-scroll, .anom-bar-container, .baseHeading, .acs-extra, .gv-fixed-design')) narrow.push([e, m]);
              // Boxes with a fixed pixel height overflow onto what's below once text is bigger or the
              // column narrower. Let those grow (never below their own height).
              if (/^(DIV|P|SPAN|SECTION|BLOCKQUOTE)$/.test(e.tagName) && e.clientHeight > 0 &&
                  e.scrollHeight > e.clientHeight + 4 && cs.overflowY === 'visible' &&
                  !e.closest('.anom-bar-container, .gv-table-scroll')) grow.push([e, cs.height]);
              // Small blocks that pin text with absolute positioning are designed graphics (title cards,
              // warning screens); they only work at their natural size, like the classification header.
              if ((cs.position === 'absolute' || cs.position === 'fixed') && e.textContent.trim()) {
                var box = e.offsetParent;
                if (box && box !== pc && pc.contains(box) && box.tagName === 'DIV' && box.textContent.length < 600 &&
                    !box.closest('.anom-bar-container, .baseHeading, .gv-fixed-design')) fixed.push(box);
              }
              // Text with a near-zero line height only works on one line: once it wraps, every line
              // is drawn at the same height (e.g. SCP-7016's "CONFIDENTIAL"). Give those normal spacing.
              if (parseFloat(cs.lineHeight) < parseFloat(cs.fontSize) * 0.5) {
                var r = document.createRange(); r.selectNodeContents(e);
                var q = r.getClientRects();
                for (var i = 1; i < q.length; i++) {
                  if (q[i].width > 1 && q[i].left < q[i - 1].left) { spaced.push(e); break; }
                }
              }
            });
            grow.forEach(function(g){
              g[0].setAttribute('data-gv-grown', '');
              g[0].style.setProperty('min-height', g[1], 'important');
              g[0].style.setProperty('height', 'auto', 'important');
            });
            fixed.forEach(function(box){ box.classList.add('gv-fixed-design'); });
            spaced.forEach(function(e){ e.style.setProperty('line-height', 'normal', 'important'); });
            wrap.forEach(function(e){
              e.style.setProperty('flex-wrap', 'wrap', 'important');
              // Stacked columns take the whole row instead of keeping their old share of it.
              [].forEach.call(e.children, function(c){
                c.style.setProperty('flex', '1 1 100%', 'important');
                c.style.setProperty('width', 'auto', 'important');
              });
            });
            narrow.forEach(function(n){ n[0].style.setProperty('max-width', 'calc(100% - ' + n[1] + 'px)', 'important'); });
            // A designed card still wider than the screen at natural size (SCP-7006's three module cards)
            // is shrunk just enough to fit, instead of being cut off at the edge.
            var fit = [];
            [].forEach.call(pc.querySelectorAll('.gv-fixed-design'), function(e){
              if (e.clientWidth > 0 && e.scrollWidth > e.clientWidth + 1)
                fit.push([e, parseFloat(getComputedStyle(e).zoom) * e.clientWidth / e.scrollWidth]);
            });
            fit.forEach(function(f){ f[0].setAttribute('data-gv-fit', ''); f[0].style.setProperty('zoom', f[1].toFixed(4), 'important'); });
          };
          apply();
          function upgradeMedia(){ $UPGRADE_MEDIA_JS }
          document.addEventListener('DOMContentLoaded', function(){
            upgradeMedia();
            if (!document.querySelector('meta[name=viewport]') && document.head) {
              var m = document.createElement('meta'); m.name = 'viewport';
              m.content = 'width=device-width, initial-scale=1'; document.head.appendChild(m);
            }
            apply(); setTimeout(apply, 400);
          });
          window.addEventListener('load', function(){ upgradeMedia(); apply(); setTimeout(apply, 1200); });
        })();
    """.trimIndent()

    /**
     * Runs after the page loads. Marks hidden black-bar redactions as tap-to-reveal,
     * optionally expands collapsibles, adds the "next article" card, and returns page metadata.
     */
    fun afterLoadJs(autoExpand: Boolean, nextSlug: String?, nextLabel: String?, nextTitle: String?) = """
        (function(){
          $UPGRADE_MEDIA_JS
          var pc = document.getElementById('page-content');
          // Black box with its own light text colour is meant to be read (e.g. a dark chat bubble), not a redaction.
          function lightText(c){
            var m = /rgba?\((\d+),\s*(\d+),\s*(\d+)/.exec(c || '');
            return !!m && (0.299 * m[1] + 0.587 * m[2] + 0.114 * m[3]) > 128;
          }
          if (pc) {
            pc.querySelectorAll('span[style],div[style]').forEach(function(e){
              var st = (e.getAttribute('style')||'').replace(/\s/g,'').toLowerCase();
              if (/background(-color)?:(black|#000\b|#000000|rgb\(0,0,0\))/.test(st) && e.textContent.trim().length &&
                  !lightText(e.style.color)) {
                e.classList.add('gv-redact');
              }
            });
            // Tables scroll sideways inside their own box; the rest of the page keeps to screen width.
            pc.querySelectorAll('table').forEach(function(t){
              if (t.parentNode.closest('table, .gv-table-scroll')) return;
              var w = document.createElement('div'); w.className = 'gv-table-scroll';
              // One-column tables are layout boxes, not data: fit them to the screen instead.
              var cols = 0;
              [].forEach.call(t.rows, function(r){
                var n = 0;
                [].forEach.call(r.cells, function(c){ n += c.colSpan; });
                cols = Math.max(cols, n);
              });
              if (cols < 2) w.classList.add('gv-fit');
              t.parentNode.insertBefore(w, t); w.appendChild(t);
            });
            if (!window.__gvRedactBound) {
              window.__gvRedactBound = true;
              document.addEventListener('click', function(ev){
                var r = ev.target.closest && ev.target.closest('.gv-redact');
                if (r) { r.classList.toggle('gv-shown'); ev.preventDefault(); }
              }, true);
            }
            if ($autoExpand) {
              pc.querySelectorAll('.collapsible-block-folded').forEach(function(f){
                f.style.display = 'none';
                var u = f.parentNode.querySelector('.collapsible-block-unfolded');
                if (u) u.style.display = 'block';
              });
            }
            var old = document.getElementById('gv-next'); if (old) old.remove();
            var ns = ${JSONObject.quote(nextSlug ?: "")};
            if (ns) {
              var a = document.createElement('a'); a.id = 'gv-next'; a.className = 'gv-next'; a.href = '/' + ns;
              var sm = document.createElement('small'); sm.textContent = 'Continue reading';
              var b = document.createElement('b'); b.textContent = ${JSONObject.quote(nextLabel ?: "")};
              var sp = document.createElement('span'); sp.textContent = ${JSONObject.quote(nextTitle ?: "")};
              a.appendChild(sm); a.appendChild(b); a.appendChild(sp);
              pc.appendChild(a);
            }
          }
          if (window.__gvRelax) window.__gvRelax();
          if (window.__gvApply) window.__gvApply(document.getElementById('gv-reader-css') ?
              document.getElementById('gv-reader-css').textContent : '');
          var t = document.getElementById('page-title');
          var r = document.querySelector('.rate-points .number');
          var tags = [].map.call(document.querySelectorAll('.page-tags a'), function(a){ return a.textContent.trim(); });
          return JSON.stringify({
            title: t ? t.textContent.trim() : document.title,
            rating: r ? r.textContent.trim() : '',
            tags: tags
          });
        })();
    """.trimIndent()

    fun expandAllJs() = """
        document.querySelectorAll('.collapsible-block-folded').forEach(function(f){
          f.style.display='none'; var u=f.parentNode.querySelector('.collapsible-block-unfolded'); if(u) u.style.display='block';
        });
    """.trimIndent()

    fun scrollToFractionJs(f: Float) =
        "window.scrollTo(0, ${f} * (document.documentElement.scrollHeight - window.innerHeight));"

    fun scrollByScreenJs(dir: Int) =
        "window.scrollBy({top: ${dir} * window.innerHeight * 0.88, behavior: 'smooth'});"

    /** Object class from the page tags, with a display colour. */
    fun objectClass(tags: List<String>): Pair<String, Int>? {
        val classes = listOf(
            "safe" to 0xFF6FCF7F, "euclid" to 0xFFE6C84A, "keter" to 0xFFE5534B, "thaumiel" to 0xFFB48EF0,
            "apollyon" to 0xFFFF3B30, "archon" to 0xFF5FB3E6, "neutralized" to 0xFF9E9E9E,
            "explained" to 0xFF9E9E9E, "decommissioned" to 0xFF9E9E9E, "pending" to 0xFFBDBDBD,
            "esoteric-class" to 0xFFE69A5F, "ticonderoga" to 0xFF5FD3C6, "cernunnos" to 0xFF8BC34A,
        )
        for ((name, color) in classes) {
            if (name in tags) return name.removeSuffix("-class").replaceFirstChar { it.uppercase() } to color.toInt()
        }
        return null
    }

    private val AD_HOSTS = listOf(
        "nitropay.com", "nitropay.net", "doubleclick.net", "googlesyndication.com", "googletagservices.com",
        "google-analytics.com", "googletagmanager.com", "adservice.google.com", "amazon-adsystem.com",
        "adnxs.com", "pubmatic.com", "rubiconproject.com", "openx.net", "criteo.com", "criteo.net",
        "casalemedia.com", "quantserve.com", "quantcount.com", "scorecardresearch.com", "taboola.com",
        "outbrain.com", "moatads.com", "3lift.com", "sharethrough.com", "indexww.com", "lijit.com",
        "sovrn.com", "teads.tv", "smartadserver.com", "gumgum.com", "33across.com", "connatix.com",
        "confiant-integrations.net", "ezoic.net", "adsafeprotected.com", "id5-sync.com", "media.net",
        "yieldmo.com", "onetag-sys.com", "rlcdn.com", "bidswitch.net", "2mdn.net", "adform.net",
    )

    fun isAdHost(host: String?): Boolean {
        val h = host?.lowercase() ?: return false
        return AD_HOSTS.any { h == it || h.endsWith(".$it") }
    }
}
