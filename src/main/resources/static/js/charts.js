'use strict';
window.ResolveCharts = (() => {
    const specs = [
        ['monthlyTrendsChart','monthlyTrends','line','#4f46e5'],
        ['statusDistributionChart','statusDistribution','doughnut','#2563eb'],
        ['categoryDistributionChart','categoryDistribution','bar','#6366f1',true],
        ['priorityDistributionChart','priorityDistribution','bar','#d97706'],
        ['departmentDistributionChart','departmentDistribution','bar','#0891b2',true],
        ['slaDistributionChart','slaDistribution','doughnut','#059669'],
        ['technicianWorkloadChart','technicianWorkload','bar','#7c3aed',true]
    ];
    const palette = ['#2563eb','#d97706','#7c3aed','#059669','#64748b','#db2777','#0891b2'];
    const semantic = {OPEN:'#2563eb',ASSIGNED:'#d97706',IN_PROGRESS:'#7c3aed',RESOLVED:'#059669',CLOSED:'#64748b',CRITICAL:'#dc2626',HIGH:'#ea580c',MEDIUM:'#d97706',LOW:'#059669',WITHIN_SLA:'#2563eb',OVERDUE:'#dc2626',RESOLVED_WITHIN_SLA:'#059669',RESOLVED_LATE:'#d97706'};
    const instances = new Map();
    let version = 0;
    function state(id, message) {
        const canvas = document.getElementById(id);
        let note = document.getElementById(id+'Message');
        if (!note) {
            note = document.createElement('p');
            note.id = id+'Message';
            note.setAttribute('role','status');
            note.style.cssText = 'position:absolute;inset:0;display:grid;place-items:center;text-align:center;padding:12px;background:white;color:#64748b;z-index:1';
            canvas.parentElement.append(note);
        }
        note.textContent = message;
        note.style.display = message ? 'grid' : 'none';
    }
    function destroy(id) {
        instances.get(id)?.destroy();
        instances.delete(id);
    }
    function render(spec, rows) {
        const [id,key,type,color,horizontal] = spec;
        if (!Array.isArray(rows) || rows.some(r => !r || typeof r.label !== 'string' || !Number.isSafeInteger(r.value) || r.value < 0)) throw new Error('Invalid analytics response');
        destroy(id);
        if (!rows.length || rows.every(r => r.value === 0)) { state(id,'No activity to display'); return; }
        const doughnut = type === 'doughnut';
        const labels = rows.map(r => ['statusDistribution','priorityDistribution','slaDistribution'].includes(key) ? r.label.replaceAll('_',' ') : r.label);
        const values = rows.map(r => r.value);
        const colors = rows.map((r,i) => semantic[r.label] || palette[i % palette.length]);
        const dataset = {label: key === 'technicianWorkload' ? 'Active assigned tickets' : 'Tickets', data:values, backgroundColor: doughnut || key === 'priorityDistribution' ? colors : color, borderColor: type === 'line' ? color : '#ffffff', borderWidth: type === 'line' ? 3 : 1};
        if (type === 'line') Object.assign(dataset,{tension:0.25,pointRadius:4,fill:false});
        if (type === 'bar') dataset.borderRadius = 5;
        const options = {responsive:true,maintainAspectRatio:false,animation:false,plugins:{legend:{display:doughnut,position:'bottom'},tooltip:{callbacks:{label:ctx => {const n=Number(horizontal?ctx.parsed.x:doughnut?ctx.parsed:ctx.parsed.y); return doughnut ? `${ctx.label}: ${n} (${(100*n/values.reduce((a,b)=>a+b,0)).toFixed(1)}%)` : `${ctx.dataset.label}: ${n}`;}}}}};
        if (doughnut) options.cutout='65%';
        else { options.indexAxis=horizontal?'y':'x'; options.scales=horizontal?{x:{beginAtZero:true,ticks:{precision:0}},y:{grid:{display:false}}}:{y:{beginAtZero:true,ticks:{precision:0}},x:{grid:{display:false}}}; }
        instances.set(id,new Chart(document.getElementById(id),{type,data:{labels,datasets:[dataset]},options}));
        state(id,'');
    }
    async function refresh() {
        const current=++version;
        specs.forEach(([id])=>state(id,'Loading analytics…'));
        try {
            if (typeof Chart !== 'function')
                throw new Error(
                    'Chart.js unavailable. Verify the local library file and refresh.'
                );
            const data=await window.ResolveAPI.dashboard();
            if(current!==version)return;
            for(const spec of specs) {
                try { render(spec,data[spec[1]]); }
                catch(e) { destroy(spec[0]); state(spec[0],'Unable to display chart: '+e.message); }
            }
        } catch(e) {
            if(current!==version)return;
            specs.forEach(([id])=>{destroy(id);state(id,e.message);});
        }
    }
    return {refresh,resize:()=>instances.forEach(chart=>chart.resize())};
})();
