(function(root){
'use strict';
const roles=['近卫','重装','先锋','狙击','术师','医疗','辅助','特种'];
const learned=[['灰喉','狙击'],['地灵','辅助'],['慕斯','近卫'],['幽灵鲨','近卫'],['杰克','近卫'],['夏栎','辅助'],['深靛','术师'],['承曦格雷伊','狙击'],['锡人','特种'],['哈洛德','医疗']];
function upgrade(d){for(const [name,role] of learned)if(!d.operators.some(o=>o.name===name)&&d.operators.length<200)d.operators.unshift({id:'learn_'+name,name,role,custom:false});d.operators.sort((a,b)=>Number(known(b))-Number(known(a)));return d;}
function known(o){return learned.some(v=>v[0]===o.name);}
const samples=[['玛恩纳','近卫'],['塞雷娅','重装'],['伊内丝','先锋'],['能天使','狙击'],['艾雅法拉','术师'],['夜莺','医疗'],['铃兰','辅助'],['阿','特种'],['银灰','近卫'],['泥岩','重装'],['桃金娘','先锋'],['白面鸮','医疗']];
const uid=()=> 'id_'+Date.now().toString(36)+'_'+Math.random().toString(36).slice(2,8);
const cleanName=n=>String(n||'').trim().replace(/\s+/g,' ');
function validName(n){n=cleanName(n);if(!n||n.length>24)throw Error('名称需要 1–24 个字符');return n;}
function integer(n,min,max){if(String(n).trim()===''||!Number.isInteger(Number(n))||Number(n)<min||Number(n)>max)throw Error('请输入 '+min+'–'+max+' 的整数');return Number(n);}
function fresh(){return {version:1,active:'default',operators:samples.map((v,i)=>({id:'op'+i,name:v[0],role:v[1],custom:false})),plans:[{id:'default',name:'我的首选阵容',targets:[],refresh:true,reserve:10,maxRefresh:20}]};}
function plan(d){return d.plans.find(p=>p.id===d.active)||d.plans[0];}
function parse(raw){if(!raw)return fresh();const d=JSON.parse(raw);if(d.version!==1||!Array.isArray(d.operators)||!Array.isArray(d.plans)||!d.plans.length)throw Error('本地数据格式无效');
if(d.operators.length>200||d.plans.length>30)throw Error('本地数据超过容量限制');
const ids=new Set();d.operators.forEach(o=>{if(typeof o.id!=='string'||ids.has(o.id))throw Error('干员编号无效');ids.add(o.id);o.name=validName(o.name);if(!roles.includes(o.role))throw Error('干员职业无效');});
const pids=new Set();d.plans.forEach(p=>{if(typeof p.id!=='string'||pids.has(p.id))throw Error('方案编号无效');pids.add(p.id);p.name=validName(p.name);p.reserve=integer(p.reserve,0,999);p.maxRefresh=integer(p.maxRefresh,1,999);p.refresh=!!p.refresh;if(!Array.isArray(p.targets))throw Error('目标列表无效');const seen=new Set();p.targets.forEach(t=>{if(!ids.has(t.id)||seen.has(t.id))throw Error('目标干员无效');seen.add(t.id);t.quantity=integer(t.quantity,1,99);t.priority=integer(t.priority,1,3);});});if(!pids.has(d.active))d.active=d.plans[0].id;return d;}
function addOperator(d,name,role){name=validName(name);if(d.operators.length>=200)throw Error('最多保存 200 名干员');if(d.operators.some(o=>o.name===name))throw Error('这个干员已经存在');if(!roles.includes(role))throw Error('请选择职业');const o={id:uid(),name,role,custom:true};d.operators.push(o);return o;}
function toggle(d,id){if(!d.operators.some(o=>o.id===id))throw Error('找不到该干员');const p=plan(d),i=p.targets.findIndex(t=>t.id===id);if(i>=0)p.targets.splice(i,1);else p.targets.push({id,quantity:1,priority:2});}
function addPlan(d,name,source){name=validName(name);if(d.plans.length>=30)throw Error('最多保存 30 个方案');if(d.plans.some(p=>p.name===name))throw Error('方案名称已存在');const p=source?JSON.parse(JSON.stringify(source)):{targets:[],refresh:true,reserve:10,maxRefresh:20};p.id=uid();p.name=name;d.plans.push(p);return p;}
function deletePlan(d,id){if(d.plans.length===1)throw Error('至少保留一个方案');d.plans=d.plans.filter(p=>p.id!==id);if(d.active===id)d.active=d.plans[0].id;}
const api={upgrade,known,roles,uid,cleanName,validName,integer,fresh,plan,parse,addOperator,toggle,addPlan,deletePlan};
if(typeof module!=='undefined'&&module.exports)module.exports=api;else root.Model=api;
})(typeof window!=='undefined'?window:globalThis);
