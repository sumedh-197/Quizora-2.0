(()=>{"use strict";
const $=(s,r=document)=>r.querySelector(s),$$=(s,r=document)=>[...r.querySelectorAll(s)];
const dr=$("#drawer"),sh=$("#shade"),mb=$("#menuBtn");
function menu(o){dr.classList.toggle("open",o);o?dr.removeAttribute("inert"):dr.setAttribute("inert","");sh.hidden=!o;mb.setAttribute("aria-expanded",o);if(o){const a=$("a.on",dr);a&&a.scrollIntoView({block:"center"})}else mb.focus({preventScroll:true})}
mb.onclick=()=>menu(true);$("#menuClose").onclick=()=>menu(false);sh.onclick=()=>menu(false);
$$("a",dr).forEach(a=>a.addEventListener("click",()=>{const id=a.getAttribute("href").slice(1),t=document.getElementById(id);menu(false);if(t&&t.tagName==="DETAILS")t.open=true}));
addEventListener("keydown",e=>{if(e.key==="Escape"){if(!$("#viewer").hidden)closeV();else if(dr.classList.contains("open"))menu(false)}});
// open target table when linked from anywhere
document.addEventListener("click",e=>{const a=e.target.closest("a.tl");if(!a)return;const t=document.getElementById(a.getAttribute("href").slice(1));if(t){t.classList.remove("hide");t.open=true}});
// scrollspy
const links=new Map($$("a[data-s]",dr).map(a=>[a.dataset.s,a]));
const io=new IntersectionObserver(es=>{es.forEach(en=>{if(en.isIntersecting){$$("a.on",dr).forEach(x=>x.classList.remove("on"));const l=links.get(en.target.id);l&&l.classList.add("on")}})},{rootMargin:"-10% 0px -80% 0px"});
$$("main > section[id], details.ent").forEach(s=>io.observe(s));
// directory search + module filter
const q=$("#q"),mod=$("#mod");
function filt(){const v=q.value.trim().toLowerCase(),m=mod.value;let n=0;
$$(".dtab tbody tr[data-n]").forEach(r=>{const ok=(!m||r.dataset.m===m)&&(!v||r.dataset.q.includes(v));r.classList.toggle("hide",!ok);const d=document.getElementById("t-"+r.dataset.n);d.classList.toggle("hide",!ok);if(ok)n++});
$("#cnt").textContent=n+" of 30 tables"+(n?"":" – no match")}
q.oninput=filt;mod.onchange=filt;
function tf(inp,tab,out){const f=()=>{const v=inp.value.trim().toLowerCase();let n=0;const rows=$$("tbody tr",tab);rows.forEach(r=>{const ok=!v||r.textContent.toLowerCase().includes(v);r.classList.toggle("hide",!ok);if(ok)n++});out.textContent=n+" of "+rows.length}
inp.oninput=f;f()}
tf($("#fq"),$("#ftab"),$("#fcnt"));tf($("#iq"),$("#itab"),$("#icnt"));
$("#exA").onclick=()=>$$("details.ent:not(.hide)").forEach(d=>d.open=true);
$("#coA").onclick=()=>$$("details.ent").forEach(d=>d.open=false);
// open table from hash on load
if(location.hash.startsWith("#t-")){const t=document.getElementById(location.hash.slice(1));t&&(t.open=true)}
// image viewer
const vw=$("#viewer"),vs=$("#vs"),vi=$("#vi");let s=1,x=0,y=0,fit=1,last=null;
const apply=()=>vi.style.transform=`translate(${x}px,${y}px) scale(${s})`;
function reset(){const W=vs.clientWidth,H=vs.clientHeight,w=vi.naturalWidth||W,h=vi.naturalHeight||H;fit=Math.min(W/w,H/h);s=fit;x=(W-w*s)/2;y=(H-h*s)/2;apply()}
function zoom(f,cx,cy){const n=Math.min(Math.max(s*f,fit*.5),fit*12);f=n/s;cx=cx??vs.clientWidth/2;cy=cy??vs.clientHeight/2;x=cx-(cx-x)*f;y=cy-(cy-y)*f;s=n;apply()}
function openV(){vw.hidden=false;document.body.style.overflow="hidden";vi.complete?reset():vi.onload=reset;$("#zc").focus()}
function closeV(){vw.hidden=true;document.body.style.overflow="";$("#erdOpen").focus()}
$("#erdOpen").onclick=openV;$("#zc").onclick=closeV;$("#zi").onclick=()=>zoom(1.3);$("#zo").onclick=()=>zoom(1/1.3);$("#zr").onclick=reset;
addEventListener("resize",()=>{if(!vw.hidden)reset()});
vs.addEventListener("wheel",e=>{e.preventDefault();const r=vs.getBoundingClientRect();zoom(e.deltaY<0?1.15:1/1.15,e.clientX-r.left,e.clientY-r.top)},{passive:false});
vs.addEventListener("dblclick",e=>{const r=vs.getBoundingClientRect();zoom(2,e.clientX-r.left,e.clientY-r.top)});
const P=new Map();
vs.addEventListener("pointerdown",e=>{vs.setPointerCapture(e.pointerId);P.set(e.pointerId,[e.clientX,e.clientY]);last=P.size===2?dist():null});
vs.addEventListener("pointermove",e=>{if(!P.has(e.pointerId))return;const o=P.get(e.pointerId);P.set(e.pointerId,[e.clientX,e.clientY]);
if(P.size===2){const d=dist(),r=vs.getBoundingClientRect(),[a,b]=[...P.values()];if(last)zoom(d/last,(a[0]+b[0])/2-r.left,(a[1]+b[1])/2-r.top);last=d}
else{x+=e.clientX-o[0];y+=e.clientY-o[1];apply()}});
const up=e=>{P.delete(e.pointerId);last=null};vs.addEventListener("pointerup",up);vs.addEventListener("pointercancel",up);
function dist(){const[a,b]=[...P.values()];return Math.hypot(a[0]-b[0],a[1]-b[1])}
})();
