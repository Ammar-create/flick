// ==GestureScript==
// @name         Link Cleaner
// @id           link-cleaner
// @version      1.1.0
// @api          1
// @author       Ammar
// @description  Resolves TikTok short links and strips share trackers (TikTok, YouTube, Instagram, X, Facebook, Amazon, generic utm) before copying.
// @needs        http,clipboard,ui
// @trigger      swipe-in
// ==/GestureScript==

// Hosts whose whole job is to hide the real URL behind a redirect.
var SHORT_HOSTS = [
    "vt.tiktok.com", "vm.tiktok.com", "vt.tiktokv.com", "t.tiktok.com",
    "bit.ly", "t.co", "fb.watch", "a.co", "amzn.to",
    "redd.it", "lnkd.in", "pin.it", "spoti.fi",
    "s.id", "tinyurl.com", "is.gd", "t.ly", "cutt.ly", "rebrand.ly",
    "buff.ly", "ow.ly", "dlvr.it", "trib.al"
];

// Parameters that exist only to say who shared it, or who clicked it.
var TRACKERS = [
    /^utm_/i, /^fbclid$/i, /^gclid$/i, /^dclid$/i, /^wbraid$/i, /^gbraid$/i,
    /^msclkid$/i, /^twclid$/i, /^ttclid$/i, /^yclid$/i, /^igshid$/i, /^igsh$/i,
    /^igsi$/i, /^mc_cid$/i, /^mc_eid$/i, /^_ga$/i, /^_gl$/i, /^_t$/i, /^_r$/i,
    /^share_link_id$/i, /^share_app_id$/i, /^share_item_id$/i,
    /^share_enter_from$/i, /^social_share_type$/i, /^tt_from$/i,
    /^sender_device$/i, /^checksum$/i, /^is_from_webapp$/i, /^is_copy_link$/i,
    /^u_code$/i, /^iid$/i, /^with_sec_did$/i, /^ref_src$/i, /^ref_url$/i,
    /^feature$/i, /^ab_channel$/i, /^si$/i, /^scm$/i, /^spm$/i, /^trk$/i,
    /^trk_/i, /^sc_channel$/i, /^sc_campaign$/i, /^sc_medium$/i, /^sc_content$/i,
    /^sc_geo$/i, /^sc_country$/i, /^mkt_tok$/i, /^vero_id$/i, /^oly_enc_id$/i,
    /^oly_anon_id$/i, /^rb_clickid$/i, /^s_cid$/i, /^elqTrackId$/i,
    /^_branch_match_id$/i, /^mibextid$/i, /^sfnsn$/i, /^rdid$/i, /^share_url$/i
];

// The few parameters that actually make a page work. Kept per host.
var KEEP = {
    "youtube.com": ["v", "list", "index", "t", "start", "app", "pp"],
    "instagram.com": ["img_index"],
    "facebook.com": ["story_fbid", "id", "fbid", "set"],
    "tiktok.com": ["lang"],
    "amazon.": ["th", "psc", "dchild"]
};

// Killed only on these hosts, because the same letter means something else elsewhere.
// t is a YouTube timestamp, but an X share token.
var PER_HOST_DROP = {
    "x.com": ["s", "t", "src", "ref_src", "ref_url"],
    "twitter.com": ["s", "t", "src", "ref_src", "ref_url"]
};

function hostOf(u) {
    var m = u.match(/^[a-z]+:\/\/([^\/?#]+)/i);
    return m ? m[1].toLowerCase() : "";
}

function matchHost(host, table) {
    var keys = Object.keys(table);
    for (var i = 0; i < keys.length; i++) {
        if (host === keys[i] || host.indexOf("." + keys[i]) > -1 ||
            host.indexOf(keys[i]) === 0) return table[keys[i]];
    }
    return null;
}

function isShortHost(host) {
    for (var i = 0; i < SHORT_HOSTS.length; i++) {
        if (host === SHORT_HOSTS[i]) return true;
    }
    return false;
}

function isTikTokShort(u, host) {
    if (host.indexOf("tiktok.com") === -1 && host.indexOf("tiktokv.com") === -1) return false;
    if (isShortHost(host)) return true;
    return /^[a-z]+:\/\/[^\/]+\/t\/[A-Za-z0-9]+\/?/i.test(u);
}

function deEscape(s) {
    return s.replace(/\\u002F/gi, "/")
        .replace(/\\u0026/gi, "&")
        .replace(/\\u003D/gi, "=")
        .replace(/\\u003F/gi, "?")
        .replace(/\\\//g, "/")
        .replace(/&amp;/gi, "&");
}

// youtu.be/ID carries the video id in the path, no redirect to follow.
function expandYouTubeShort(u) {
    var m = u.match(/^[a-z]+:\/\/youtu\.be\/([A-Za-z0-9_-]{6,20})(\?[^#]*)?/i);
    if (!m) return u;
    var rest = m[2] ? m[2].replace(/^\?/, "&") : "";
    return "https://www.youtube.com/watch?v=" + m[1] + rest;
}

// instagr.am/p/ID is just instagram.com with a shorter domain.
function expandInstagramShort(u) {
    return u.replace(/^([a-z]+:\/\/)instagr\.am\//i, "$1www.instagram.com/");
}

// The short-link redirect is behind a bot wall, but oEmbed answers and carries the id.
function resolveTikTokId(u) {
    var body = http.get("https://www.tiktok.com/oembed?url=" + encodeURIComponent(u));
    if (!body || body.indexOf("Error:") === 0) return "";
    var m = body.match(/"embed_product_id"\s*:\s*"(\d{10,25})"/);
    if (!m) m = body.match(/player\/v1\/(\d{10,25})/);
    return m ? m[1] : "";
}

// Generic shortener: read the page and hope it exposes a canonical target.
function extractTarget(body) {
    var m, cand = null;
    m = body.match(/"canonical"\s*:\s*"([^"]+)"/);
    if (m) cand = deEscape(m[1]);
    if (!cand) {
        m = body.match(/"shareUrl"\s*:\s*"([^"]+)"/);
        if (m) cand = deEscape(m[1]);
    }
    if (!cand) return "";
    if (!/^https?:\/\//i.test(cand)) return "";
    if (cand.indexOf("%25") > -1) {
        try { cand = decodeURIComponent(cand); } catch (e) { }
    }
    return cand;
}

function stripTrackers(u) {
    var m = u.match(/^([a-z]+:\/\/[^\/?#]+)([^?#]*)(\?[^#]*)?(#.*)?$/i);
    if (!m) return { url: u, removed: 0 };

    var base = m[1], path = m[2] || "", query = m[3] || "";
    if (!query) return { url: base + path, removed: 0 };

    var host = hostOf(base);
    var keep = matchHost(host, KEEP);
    var forced = matchHost(host, PER_HOST_DROP) || [];
    var pairs = query.slice(1).split("&");
    var out = [], removed = 0;

    for (var i = 0; i < pairs.length; i++) {
        var p = pairs[i];
        if (!p) continue;
        var key = p.split("=")[0];
        var name = "";
        try { name = decodeURIComponent(key); } catch (e) { name = key; }

        var drop = forced.indexOf(name) > -1;
        for (var t = 0; t < TRACKERS.length && !drop; t++) {
            if (TRACKERS[t].test(name)) drop = true;
        }
        if (!drop && keep !== null && keep.indexOf(name) === -1) drop = true;

        if (drop) removed++;
        else out.push(p);
    }

    var url = base + path + (out.length ? "?" + out.join("&") : "");
    return { url: url, removed: removed };
}

function clean(raw) {
    var url = raw.replace(/^[\s<("']+/, "").replace(/[\s>)"'.,]+$/, "");
    if (!/^https?:\/\//i.test(url)) url = "https://" + url;

    url = expandYouTubeShort(url);
    url = expandInstagramShort(url);

    var host = hostOf(url);
    var removed = 0;
    var note = "";

    if (isTikTokShort(url, host)) {
        var id = resolveTikTokId(url);
        if (!id) {
            return { url: url, removed: 0, note: "TikTok short link could not be resolved" };
        }
        // The handle only lives in the redirect header, which the bot wall eats.
        // ID alone is enough: the embed URL plays the same video with no share token.
        url = "https://www.tiktok.com/embed/v2/" + id;
        removed += 1;
        note = "Resolved by video id, no handle available";
    } else if (isShortHost(host)) {
        var body = http.get(url);
        if (!body || body.indexOf("Error:") === 0) {
            return { url: url, removed: 0, note: "Short link could not be opened, offline?" };
        }
        var target = extractTarget(body);
        if (!target) {
            return { url: url, removed: 0, note: "Short link, no destination found" };
        }
        url = target;
        removed += 1;
    }

    var res = stripTrackers(url);
    return { url: res.url, removed: removed + res.removed, note: note };
}

function pickUrl() {
    if (args && args.url) return String(args.url);
    var clip = clipboard.text() || "";
    var m = clip.match(/https?:\/\/[^\s"'<>]+/i);
    if (m) return m[0];
    var sel = ui.selectedText() || "";
    m = sel.match(/https?:\/\/[^\s"'<>]+/i);
    return m ? m[0] : "";
}

(function () {
    var raw = pickUrl();
    if (!raw) {
        ui.toast("No link on clipboard or selection");
        return;
    }
    var out = clean(raw);
    clipboard.setText(out.url);
    if (out.note) ui.toast(out.note);
    else if (out.removed > 0) ui.toast("Clean link copied, " + out.removed + " tracker(s) cut");
    else ui.toast("Clean link copied, nothing to cut");
})();
