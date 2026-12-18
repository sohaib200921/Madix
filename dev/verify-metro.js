/** node dev/verify-metro.js /path/to/unpacked/payload */
'use strict';
const assert=require('node:assert/strict');
const M=require(require('node:path').resolve(process.argv[2],'public/assets/js/metro-model.js'));
const eq=(actual,expected,description)=>{
    assert.deepEqual(actual,expected,description);
    console.log('PASS '+description);
};
const data={sites:{},devices:{},ttl:120,powerTtl:120,linkTtl:120};
for (const [i,parent] of [null,1,2,2,1,5].entries()) {
    const id=i+1;
    const profile={time:50,parent,gateway:id,source:!parent};
    data.sites[id]={id,subs:[0,0,48,36,5,7][i],profiles:[profile],devices:[id]};
    const down=id>1 && id<5;
    const d=data.devices[id]={power:[],quality:[],metrics:[[100,1,20,1e6,2e6],[200,1,18,2e6,1e6]],outages:[]};
    if (down) {
        d.metrics.push([200+id,0,null,null,null]);
        d.outages.push([id,200+id,300+id,'unknown','auto']);
    }
    d.metrics.push([300+id,1,10,3e6,1e6]);
}
data.devices[2].power=[[106,12.8,30],[168,10.7,31]];
data.devices[2].quality=[[187,18,-70]];
M.prepare(data);
const at=t=>M.scene(data,t);
eq(at(99).nodes[2].state,'unknown','no future sample');
eq(M.clients(data,100),120,'complete session total');
eq(at(150).nodes[2].power[1],12.8,'pre-event voltage');
eq(at(188).nodes[2].link[1],18,'loss event');
eq(at(201).groups.length,0,'before outage');
eq(at(203).groups[0].members,[2,3],'ordered progression');
eq(at(205).groups,[{id:2,members:[2,3,4],since:202,subs:84,likely:true}],'one incident and 84 subscriptions');
eq(at(205).nodes[5].state,'up','independent path stays online');
eq(M.clients(data,205),null,'incomplete session count is not zero');
eq(at(302).nodes[2].outages.length,0,'end of outage excluded');
eq(at(305).nodes[4].rx,3,'recovered download rate');
eq(at(310).groups.length,0,'fully recovered');
eq(at(500).nodes[2].state,'unknown','stale is not down');
eq(at(500).nodes[2].power,null,'expire old voltage');
// Child IDs precede parent IDs here. The five minutes start at the root, not at each hop.
const chain={sites:{},devices:{},ttl:120};
for (const [id,parent,since] of [[1,2,700],[2,3,640],[3,4,400],[4,null,200]]) {
    chain.sites[id]={id,devices:[id],subs:id,profiles:[{time:50,gateway:id,parent,source:!parent}]};
    chain.devices[id]={metrics:[[since,0]],outages:[],quality:[],power:[]};
}
const incidents=M.scene(M.prepare(chain),710).groups;
eq(incidents.map(g=>[g.id,g.subs]),[[4,7],[2,3]],'successive incidents on a long path');
eq(incidents.every(g=>g.members.includes(g.id)),true,'origin belongs to its own incident');
eq(incidents[1].since,640,'late child starts a new time window');
chain.sites[4].profiles[0].time=250;
eq(M.scene(chain,710).groups[0].likely,false,'feed confirmation after onset cannot establish the origin');
data.sites[3].profiles.push({time:202,gateway:3,parent:2,backup:5});
eq(at(205).groups.map(g=>g.subs),[36,48],'alternate feed excluded from attribution');
data.sites[3].profiles.pop();
data.sites[2].profiles[0].uncertain=true;
eq(at(205).groups[0].likely,false,'unverified upstream cannot be a likely origin');
data.sites[2].profiles[0].uncertain=false;
data.sites[3].profiles[0].time=206;
eq(at(205).groups[0].members,[2,4],'later feed configuration cannot rewrite history');
data.sites[3].profiles[0].time=50;
data.devices[3].metrics=[];
eq(at(205).nodes[3].state,'record','outage log without a poll is distinct');
data.devices[3].outages=[];
eq(at(205).nodes[3].state,'unknown','measurement gap');
eq(at(205).groups[0].subs,36,'unknown excluded from impact');
data.sites[2].subs=null;
eq(at(205).groups[0].subs,null,'no subscriber permission');
eq(M.simulate(180,300,85,20,3),{load:240,ratio:80,spare:60,margin:15,slots:5,state:'safe'},'market 20');
eq(M.simulate(180,300,85,45,3),{load:315,ratio:105,spare:-15,margin:-60,slots:0,state:'excess'},'market 45');
eq(M.simulate(180,300,85,30,3).state,'margin','only margin exceeded');
eq(M.simulate(180,300,85,25,3).slots,0,'exact threshold');
eq(M.simulate(null,300,85,25,3),null,'absent peak');
eq(M.simulate(0,300,85,0,3).load,0,'measured zero');
eq(M.simulate(100,0,85,20,3),null,'zero capacity rejected');
eq(M.simulate(100,300,85,1.5,3),null,'noninteger subscriber count');
eq(M.simulate(100,300,85,1,0),null,'zero demand rejected');
const days=Array.from({length:8},(_,i)=>['2026-04-0'+(i+1),100+i*5,20]);
const forecast=(d,limit=165)=>M.forecast(d,'2026-04-09',limit);
eq(forecast(days).eta,5,'trend uses calendar days');
eq(forecast(days.slice(2)).status,'sparse','few days');
eq(forecast(days.map(([s,v])=>[s,v,1])).status,'sparse','low hourly coverage');
eq(forecast(days,120).status,'reached','existing pressure');
eq(forecast(days.map(([s])=>[s,50,24])).status,'stable','flat trend');
eq(forecast(days,900).status,'far','forecast horizon');
eq(forecast(days.map(([s],i)=>[s,i%2?140:70,20])).status,'irregular','unreliable fit');
