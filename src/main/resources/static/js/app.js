'use strict';
(async () => {
const api = window.ResolveAPI;
const logoutButton = document.getElementById("logoutButton");
logoutButton.addEventListener("click", async () => { logoutButton.disabled=true; try { await api.logout(); } catch(e) { alert(e.message); logoutButton.disabled=false; } });
const me = await api.me();
const roleTitle = {ADMIN:"Service operations",TECHNICIAN:"Technician workspace",EMPLOYEE:"Employee support"}[me.role];
document.body.dataset.role=me.role;
const admin = me.role === "ADMIN";
const canUpdate = t => admin ? Boolean(next[t.status]) : me.role === "TECHNICIAN" ? ["ASSIGNED","IN_PROGRESS"].includes(t.status) : t.status === "RESOLVED";
const $ = id => document.getElementById(id);
const put = (id, value) => { $(id).textContent = value ?? '—'; };
const priorities = ['CRITICAL','HIGH','MEDIUM','LOW'];
const sla = ['WITHIN_SLA','OVERDUE','RESOLVED_WITHIN_SLA','RESOLVED_LATE'];
const next = {ASSIGNED:'IN_PROGRESS', IN_PROGRESS:'RESOLVED', RESOLVED:'CLOSED'};
const label = value => value == null ? '—' : String(value).toLowerCase().replaceAll('_',' ').replace(/^./, c => c.toUpperCase());
const date = value => { if (!value) return '—'; const d = new Date(value); return Number.isNaN(d.getTime()) ? String(value) : d.toLocaleString(); };
const el = (tag, text, cls) => { const node = document.createElement(tag); if (text != null) node.textContent = text; if (cls) node.className = cls; return node; };
const badgeClass = value => ({WITHIN_SLA:'success', RESOLVED_WITHIN_SLA:'success', RESOLVED_LATE:'danger', OVERDUE:'overdue'})[value] || ([...priorities,'OPEN','ASSIGNED','IN_PROGRESS','RESOLVED','CLOSED'].includes(value) ? value.toLowerCase().replaceAll('_','-') : 'neutral');
const badge = value => el('span', label(value), 'badge badge-' + badgeClass(value));
function detailBadge(id, value) { $(id).className = badge(value).className; put(id,label(value)); }
function toast(message, type='success') { const node = el('div',message,'toast '+type); $('toastContainer').append(node); setTimeout(() => node.remove(),5000); }
function error(id, message='') { put(id,message); $(id).hidden = !message; }
function options(id, items, key, name, placeholder) { const select = $(id), previous = select.value; select.replaceChildren(new Option(placeholder,''), ...items.map(item => new Option(name(item), String(key(item))))); if ([...select.options].some(o => o.value === previous)) select.value = previous; }
function enums(id, values, placeholder) { options(id,values,v=>v,label,placeholder); }
function row(body, values) { const tr = el('tr'); values.forEach(value => { const td = el('td'); if (value instanceof Node) td.append(value); else td.textContent = value ?? '—'; tr.append(td); }); body.append(tr); }
function table(id, items, columns, render) { const body = $(id); body.replaceChildren(); if (!items.length) { const tr=el('tr'), td=el('td','No records found','empty-state'); td.colSpan=columns; tr.append(td); body.append(tr); } else items.forEach(item => row(body,render(item))); }
function button(text, action) { const b=el('button',text,'btn btn-secondary btn-sm'); b.type='button'; b.addEventListener('click',action); return b; }
function navigate(page) { document.querySelectorAll('.page').forEach(p => { const active=p.id==='page-'+page; p.hidden=!active; p.classList.toggle('active',active); }); document.querySelectorAll('[data-page]').forEach(b=>{const active=b.dataset.page===page;b.classList.toggle('active',active);if(active)b.setAttribute('aria-current','page');else b.removeAttribute('aria-current');}); put('breadcrumbPage',({overview:'Overview',tickets:'Tickets',technicians:'Technicians',sla:'SLA Policies'})[page]); $('sidebar').classList.remove('open'); $('menuToggle').setAttribute('aria-expanded','false'); if(admin&&page==='overview')requestAnimationFrame(()=>window.ResolveCharts.resize()); }
function connection(ok) { put('systemStatus',ok?'Connected to server':'Connection check failed'); $('systemStatusDot').classList.toggle('online',ok); $('systemStatusDot').classList.toggle('offline',!ok); }
async function summary() { try { const s=admin?await api.summary():await personalSummary(); for (const k of ['totalTickets','activeTickets','completedTickets','overdueTickets']) put(k,s[k]); put('averageResolutionHours',s.averageResolutionHours == null?'—':Number(s.averageResolutionHours).toFixed(1)+' h'); put('slaComplianceRate',s.slaComplianceRate == null?'—':Number(s.slaComplianceRate).toFixed(1)+'%'); connection(true); } catch(e) { connection(false); throw e; } }
async function master() { const [employees,categories,techs,active,policies]=await Promise.all([me.role==='TECHNICIAN'?Promise.resolve([]):api.employees(),api.categories(),admin?api.technicians():Promise.resolve([]),admin?api.activeTechnicians():Promise.resolve([]),api.policies()]); options('ticketEmployee',employees,x=>x.employeeId,x=>x.name,'Select employee'); options('ticketCategory',categories,x=>x.categoryId,x=>x.categoryName,'Select category'); options('categoryFilter',categories,x=>x.categoryId,x=>x.categoryName,'All categories'); options('technicianFilter',techs,x=>x.technicianId,x=>x.name,'All technicians'); options('assignTechnician',active,x=>x.technicianId,x=>x.name,'Select technician'); put('technicianCount',`${techs.length} technicians`); table('techniciansTableBody',techs,5,t=>[t.technicianId,t.name,t.email,t.specialization,el('span',t.isActive?'Active':'Inactive','badge badge-'+(t.isActive?'active':'inactive'))]); table('slaPoliciesTableBody',policies,3,p=>[p.slaPolicyId,badge(p.priority),p.resolutionHours]); }
const filterIds={keyword:'keywordFilter',status:'statusFilter',priority:'priorityFilter',categoryId:'categoryFilter',technicianId:'technicianFilter',slaStatus:'slaFilter'};
let sequence=0;
async function tickets() { const version=++sequence; const filters=Object.fromEntries(Object.entries(filterIds).filter(([key])=>admin||key!=='technicianId').map(([key,id])=>[key,$(id).value.trim()])); const data=await api.tickets(filters); if(version!==sequence)return; put('ticketCount',`${data.length} tickets`); table('ticketsTableBody',data,10,t=>{ const actions=el('div',null,'table-actions'); actions.append(button('View',()=>run(()=>details(t.ticketId)))); if(admin&&t.status==='OPEN')actions.append(button('Assign',()=>assign(t))); if(canUpdate(t))actions.append(button('Update',()=>update(t))); return [t.ticketId,t.title,t.employeeName,t.categoryName,badge(t.priority),badge(t.status),t.technicianName??'Unassigned',badge(t.slaStatus),date(t.slaDeadline),actions]; }); }
async function recent() { const data=await api.tickets(); table('recentTicketsBody',data.slice(0,5),6,t=>[t.ticketId,button(t.title,()=>run(()=>details(t.ticketId))),badge(t.priority),badge(t.status),badge(t.slaStatus),date(t.createdAt)]); }
let selected=null, detailSequence=0;
async function details(id) { const version=++detailSequence; const [t,history]=await Promise.all([api.ticket(id),api.history(id)]); if(version!==detailSequence)return; selected=t; put('detailsTitle',t.title); put('detailsTicketId','Ticket ID: '+t.ticketId); detailBadge('detailsStatus',t.status); detailBadge('detailsPriority',t.priority); detailBadge('detailsSlaStatus',t.slaStatus); for(const [suffix,key] of Object.entries({Description:'description',Employee:'employeeName',Department:'department',Category:'categoryName',Technician:'technicianName'}))put('details'+suffix,t[key]); for(const [suffix,key] of Object.entries({CreatedAt:'createdAt',UpdatedAt:'updatedAt',SlaDeadline:'slaDeadline',ResolvedAt:'resolvedAt',ClosedAt:'closedAt'}))put('details'+suffix,date(t[key])); const timeline=$('ticketHistoryTimeline'); timeline.replaceChildren(); if(!history.length)timeline.append(el('li','No history available')); history.forEach(h=>{const item=el('li',null,'timeline-item'); item.append(el('p',`${label(h.oldStatus)} → ${label(h.newStatus)}`,'timeline-title'),el('p',date(h.changedAt),'timeline-date'),el('p',h.remarks??'','timeline-remarks')); timeline.append(item);}); $('detailsAssignButton').hidden=!admin||t.status!=='OPEN'; $('detailsUpdateStatusButton').hidden=!canUpdate(t); if(!$('ticketDetailsPanel').open)$('ticketDetailsPanel').showModal(); }
function assign(t) { $('assignTicketForm').reset(); error('assignTicketError'); $('assignTicketId').value=t.ticketId; $('assignTicketModal').showModal(); }
function update(t) { $('updateStatusForm').reset(); error('updateStatusError'); $('statusTicketId').value=t.ticketId; enums('newTicketStatus',[next[t.status]],'Select status'); $('newTicketStatus').value=next[t.status]; $('updateStatusModal').showModal(); }
async function refresh() { const results=await Promise.allSettled([summary(),tickets(),recent(),master(),admin?window.ResolveCharts.refresh():Promise.resolve()]); const failures=results.filter(r=>r.status==='rejected'); if(failures.length)throw new Error(failures.map(r=>r.reason.message).join('; ')); }
async function run(task) { try { await task(); } catch(e) { toast(e.message,'error'); } }
function submit(formId,buttonId,errorId,modalId,action) { $(formId).addEventListener('submit',async event=>{event.preventDefault(); const b=$(buttonId); if(b.disabled)return; b.disabled=true; error(errorId); try { await action(); } catch(e) { error(errorId,e.message); b.disabled=false; return; } $(modalId).close(); b.disabled=false; toast('Saved successfully'); await run(async()=>{await refresh(); if($('ticketDetailsPanel').open && selected)await details(selected.ticketId);}); }); }
document.querySelectorAll('[data-page]').forEach(b=>b.addEventListener('click',()=>navigate(b.dataset.page)));
document.querySelectorAll('[data-close]').forEach(b=>b.addEventListener('click',()=>$(b.dataset.close).close()));
$('menuToggle').addEventListener('click',()=>{const open=$('sidebar').classList.toggle('open'); $('menuToggle').setAttribute('aria-expanded',String(open));});
// Keep keyboard dismissal in the workspace scope; restore focus to the toggle.
document.addEventListener('keydown',e=>{
  if(e.key!=='Escape'||!$('sidebar').classList.contains('open')||document.querySelector('dialog[open]'))return;
  $('sidebar').classList.remove('open');
  $('menuToggle').setAttribute('aria-expanded','false');
  $('menuToggle').focus();
});
$('viewAllTickets').addEventListener('click',()=>navigate('tickets'));
$('refreshButton').addEventListener('click',()=>run(refresh));
$('createTicketButton').addEventListener('click',()=>{$('createTicketForm').reset();if(!admin)$('ticketEmployee').value=String(me.employeeId);error('createTicketError');$('createTicketModal').showModal();});
$('ticketDetailsPanel').addEventListener('close',()=>{detailSequence++; selected=null;});
$('detailsAssignButton').addEventListener('click',()=>{if(selected)assign(selected);});
$('detailsUpdateStatusButton').addEventListener('click',()=>{if(selected&&canUpdate(selected))update(selected);});
$('ticketFilterForm').addEventListener('submit',e=>{e.preventDefault();run(tickets);});
let timer; $('keywordFilter').addEventListener('input',()=>{clearTimeout(timer);timer=setTimeout(()=>run(tickets),300);});
Object.values(filterIds).filter(id=>id!=='keywordFilter').forEach(id=>$(id).addEventListener('change',()=>run(tickets)));
$('resetFilters').addEventListener('click',()=>{$('ticketFilterForm').reset();run(tickets);});
submit('createTicketForm','submitTicketButton','createTicketError','createTicketModal',()=>api.create({title:$('ticketTitle').value.trim(),description:$('ticketDescription').value.trim(),employeeId:admin?Number($('ticketEmployee').value):me.employeeId,categoryId:Number($('ticketCategory').value),priority:$('ticketPriority').value}));
submit('assignTicketForm','submitAssignmentButton','assignTicketError','assignTicketModal',()=>api.assign($('assignTicketId').value,{technicianId:Number($('assignTechnician').value)}));
submit('updateStatusForm','submitStatusButton','updateStatusError','updateStatusModal',()=>api.status($('statusTicketId').value,{status:$('newTicketStatus').value,remarks:$('statusRemarks').value.trim()}));
enums('priorityFilter',priorities,'All priorities'); enums('ticketPriority',priorities,'Select priority'); enums('slaFilter',sla,'All SLA statuses');
put('currentDate',new Date().toLocaleDateString(undefined,{dateStyle:'long'}));
async function personalSummary(){const ts=await api.tickets();const done=ts.filter(t=>['RESOLVED','CLOSED'].includes(t.status));const durations=done.filter(t=>t.resolvedAt).map(t=>(new Date(t.resolvedAt)-new Date(t.createdAt))/3600000);return {totalTickets:ts.length,activeTickets:ts.length-done.length,completedTickets:done.length,overdueTickets:ts.filter(t=>t.slaStatus==='OVERDUE').length,averageResolutionHours:durations.length?durations.reduce((a,b)=>a+b,0)/durations.length:null,slaComplianceRate:done.length?100*done.filter(t=>t.slaStatus==='RESOLVED_WITHIN_SLA').length/done.length:null};}
if(!admin){document.querySelectorAll('[data-page="technicians"], .chart-grid').forEach(n=>n.hidden=true);document.querySelectorAll('.chart-grid').forEach(n=>{n.style.display='none';if(n.previousElementSibling)n.previousElementSibling.hidden=true;});$('technicianFilter').disabled=true;$('ticketEmployee').disabled=true;document.querySelector('#page-overview h2')?.replaceChildren(document.createTextNode('My ticket overview'));}
if(me.role==='TECHNICIAN')$('createTicketButton').hidden=true;
const accountBar=el('div',null,'account-bar');const identity=el('div',null,'account-identity');identity.append(el('span',me.username.slice(0,2).toUpperCase(),'avatar'),el('div',me.username+' · '+label(me.role)));accountBar.append(identity,button(admin?'Manage users & settings':'Account settings',()=>location.href='/account.html'),button('Sign out',()=>run(async()=>{const r=await fetch('/api/csrf');if(!r.ok)throw Error('Could not sign out');const t=await r.json();const result=await fetch('/logout',{method:'POST',headers:{[t.headerName]:t.token}});if(!result.ok)throw Error('Could not sign out');location.replace('/login.html?logout');})));$('sidebar').insertBefore(accountBar,$('sidebar').querySelector('.sidebar-footer'));

if(me.username.startsWith('demo_')){const banner=el('p','Portfolio demo · Your sample tickets are isolated from other visitors. The workspace resets on restart.','demo-notice');document.querySelector('#page-overview').prepend(banner);}
const heading=document.querySelector('#page-overview .page-heading');heading.querySelector('.eyebrow').textContent=roleTitle;heading.querySelector('h2').textContent=admin?'Service desk overview':me.role==='TECHNICIAN'?'My assigned work':'My support requests';heading.querySelector('p').textContent=admin?'Monitor service performance and manage your team.':me.role==='TECHNICIAN'?'Prioritize assigned requests and record resolutions.':'Submit requests, follow progress and confirm resolutions.';
if(!admin){document.querySelector('[data-page="tickets"] span:last-child').textContent=me.role==='TECHNICIAN'?'Assigned tickets':'My tickets';document.querySelector('#page-tickets h2').textContent=me.role==='TECHNICIAN'?'Assigned tickets':'My tickets';$('technicianFilter').closest('label')?.setAttribute('hidden','');}
window.addEventListener('pageshow',e=>{if(e.persisted)location.reload();});
document.body.classList.remove('workspace-booting');$('workspaceBoot').hidden=true;
$('loadingOverlay').hidden=false; run(refresh).finally(()=>$('loadingOverlay').hidden=true);
})().catch(e=>{ console.error(e); const boot=document.getElementById("workspaceBoot");if(boot){boot.replaceChildren();const title=document.createElement("strong");title.textContent="Could not connect to ResolveIQ";const message=document.createElement("p");message.textContent=e.message;const retry=document.createElement("a");retry.href="/login.html";retry.textContent="Return to sign in";boot.append(title,message,retry);} const overlay=document.getElementById("loadingOverlay"); if(overlay)overlay.hidden=true; const node=document.createElement("p"); node.setAttribute("role","alert"); node.textContent="Workspace initialization failed: "+e.message; document.querySelector(".page-container")?.prepend(node); });

