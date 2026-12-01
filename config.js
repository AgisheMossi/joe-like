/* =====================================================================
   CONFIG DU SITE JOE LIKE
   C'est le seul fichier à modifier pour changer les contenus.
   Attention : garde les virgules, les guillemets "..." et les { } tels quels.
   ===================================================================== */

/* ---------- TITRES ----------
   Chaque ligne = un titre. La 1re ligne joue track-01.mp3, la 2e track-02.mp3, etc.
   t = titre, a = artistes, d = durée en secondes
   Facultatif : c = pochette de ce titre (ex. c:"cover-03.jpg")
                l = paroles (ex. l:`premier vers
deuxième vers`)  */
var TRACKS=[
{t:"Mon Combat",a:"Joe Like",d:178},
{t:"Sawa",a:"Lurhex Prod, Joe Like, Rajul Malik, Benika Zey",d:200},
{t:"Nisha Kulewa",a:"Joe Like",d:190},
{t:"Njo Vile",a:"Joe Like feat. Demba Nyama Mkali",d:210},
{t:"Njo Vile (remix)",a:"Joe Like x Hiro feat. Innoss’B",d:259},
{t:"Lobi",a:"Joe Like",d:207},
{t:"Maman Eh",a:"Joe Like feat. Gaz Mawete",d:213},
{t:"Niache",a:"Joe Like",d:209},
{t:"I Love You",a:"Joe Like, Fernando, Isras Mello",d:226},
{t:"Tikala",a:"Joe Like, Lurhex Prod",d:156},
{t:"Eeeh ChaCha",a:"Joe Like",d:191}
];

/* ---------- CONCERTS ----------
   Une ligne par concert. Les dates passées disparaissent toutes seules.
   Exemple :
   {date:"2027-02-14",time:"20:30",city:"Paris",venue:"La Maroquinerie",url:"https://lien-billetterie",full:false},
   (time, url et full sont facultatifs ; full:true affiche « Complet ») */
var CONCERTS=[
];

/* ---------- ACTUALITÉS ----------
   Une ligne par actualité (les 5 plus récentes s'affichent sur l'accueil).
   Exemple :
   {date:"2026-12-05",title:"Nouveau clip disponible",text:"Le clip de Mon Combat est sorti.",url:"https://youtube.com/...",img:"photo-03.jpg"},
   (text, url et img sont facultatifs) */
var NEWS=[
];

/* ---------- CONTACT ----------
   whatsapp : numéro avec l'indicatif du pays, sans + ni espaces (ex. "243810000000")
   email : adresse de contact (réservations, presse) */
var CONTACT={whatsapp:"",email:""};

/* ---------- LISTE DE FANS ----------
   Colle ici le lien de ton Google Forms (ex. "https://forms.gle/xxxx").
   Si tu laisses vide mais que l'e-mail ci-dessus est rempli, le bouton ouvrira un e-mail. */
var FANS_URL="";

/* ---------- NOTIFICATIONS (nouveau titre, concert...) ----------
   Colle ici l'App ID de ton compte OneSignal (voir les étapes données avec le site).
   Laisse vide pour ne pas afficher le bouton « Activer les notifications ». */
var ONESIGNAL_APP_ID="";
