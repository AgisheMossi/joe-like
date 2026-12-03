/* Langue du site : français (par défaut) ou anglais.
   Le choix se fait dans Menu ⋮ → Paramètres → Langue. */
var EN={
nav_home:"Home",nav_music:"Music",nav_about:"About",nav_aria:"Main navigation",
tag:"Congolese rumba, Afrobeat, Afro-pop and R&amp;B.",
listen:"Listen to Joe Like",pause:"Pause",
gallery:"In pictures",scroll:"Scroll to climb",
next_concert:"Next concert",all_dates:"See all dates",
news:"News",listen_h:"Listen",all_tracks:"All tracks",
stay:"Stay connected",stay_t:"Get notified about new releases and concert dates.",join:"Join the list",
music_h:"Music",clips:"Videos",clips_t:"Videos open from YouTube.",everywhere:"Listen everywhere",
about_h:"About",
b1:"Born on March 24 in Goma, Democratic Republic of Congo, Jonathan Lukambo, known as Joe Like, is a multifaceted artist. Nurtured by the intoxicating rhythms of Africa and the soulful melodies of America, he developed a consuming passion for music at a very young age.",
b2:"From a deeply religious and music-loving family, Joe was introduced to music from an early age. His father, a pastor, passed on his passion for the guitar, teaching him chords and playing techniques. His mother, a choir member and deaconess, instilled in him a sense of rhythm and harmony, taking him to sing in the church choir.",
b3:"These musical influences shaped his artistic identity and allowed him to develop a unique style, blending the traditional sounds of Congolese rumba with the modern rhythms of Afrobeat, Afro-pop and R&amp;B.",
follow:"Follow Joe",site_phone:"The site on your phone",install:"Install the app",share:"Share the site",press_h:"Press",press_kit:"Press kit",
settings:"Settings",join_fans:"Join the fan list",label_menu:"Label: Lurhex Production",legal:"Legal and privacy",
close:"Close",close_b:"Close",download:"Download",
now_playing:"Now playing",swipe_hint:"Swipe the photo to change track",
prev:"Previous track",next:"Next track",playpause:"Play or pause",seek:"Position in the track",close_player:"Close the player",open_player:"Open the player",yt_aria:"Play Joe Like's videos on YouTube",
cal:"Add to calendar",sold:"Sold out",tickets:"Tickets",ics:"Joe Like live in ",
no_dates:"No concert dates announced yet. Follow Joe Like and Lurhex Production on Instagram for upcoming concerts.",
listen_x:"Play ",see_photo:"Show photo",lyrics:"Lyrics",
share_txt:"Check out Joe Like's music",copied:"Link copied",
fan_sub:"Sign me up to Joe Like's list",fan_body:"Hello, I would like to receive news from Joe Like.",
install_t:"Install the app",
install_ios:"Tap Safari's Share button, then “Add to Home Screen”.",
install_and:"Tap the browser's ⋮ menu, then “Install app” or “Add to Home screen”.",
install_p2:"The site will then open full screen, like an app.",
set_h:"Settings",theme:"Theme",theme_s:"Look of the site",t_auto:"Auto",t_light:"Light",t_dark:"Dark",
chain:"Play next track automatically",chain_s:"Starts the next track on its own",lang_h:"Language",
set_note:"Your choices are kept on this phone. Site version: 6.",
contact_h:"Contact",contact_p:"Bookings, press, collaborations:",ig_joe:"Joe's Instagram",label_b:"Label",
legal_h:"Legal and privacy",
legal_1:"<b>Copyright.</b> The tracks, photos and texts on this site belong to Joe Like and his rights holders. Reproduction without permission is prohibited.",
legal_2:"<b>Personal data.</b> This site has no accounts, forms or tracking tools. Your preferences (theme, playback) stay on your phone. Fonts come from Google Fonts, and videos from YouTube only if you tap the thumbnail.",
legal_3:"<b>Hosting.</b> Firebase Hosting (Google).",
p_back:"← Back to the site",p_sub:"Press kit · Congolese rumba, Afrobeat, Afro-pop and R&amp;B",p_print:"Print / save as PDF",
p_brief:"At a glance",p_name:"Name",p_birth:"Born",p_birth_v:"March 24, Goma (Democratic Republic of Congo)",
p_genres:"Genres",p_genres_v:"Congolese rumba, Afrobeat, Afro-pop, R&amp;B",p_label:"Label",
p_bio:"Biography",p_tracks:"Tracks",p_links:"Links",p_photos_t:"Tap “Download” under a photo to save it.",
p_dl:"Download",p_label_ig:"Contact the label (Instagram)",p_alt:"Press photo of Joe Like "
};
var LANG="fr";
try{var _s=JSON.parse(localStorage.getItem("joelike_settings")||"{}");LANG=_s.lang||((navigator.language||"fr").toLowerCase().indexOf("en")===0?"en":"fr")}catch(e){}
function t(k,fr){return LANG==="en"&&EN[k]!==undefined?EN[k]:fr}
function applyLang(){
  document.documentElement.lang=LANG;
  document.querySelectorAll("[data-i]").forEach(function(el){
    if(el.dataset.fr===undefined)el.dataset.fr=el.innerHTML;
    el.innerHTML=(LANG==="en"&&EN[el.dataset.i]!==undefined)?EN[el.dataset.i]:el.dataset.fr;
  });
  document.querySelectorAll("[data-ia]").forEach(function(el){
    if(el.dataset.iafr===undefined)el.dataset.iafr=el.getAttribute("aria-label");
    el.setAttribute("aria-label",(LANG==="en"&&EN[el.dataset.ia]!==undefined)?EN[el.dataset.ia]:el.dataset.iafr);
  });
}
