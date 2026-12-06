const assert = require('node:assert/strict');
const fs = require('node:fs');
const {MongoClient, ObjectId, BSON} = require('../sinergia-infra/node_modules/mongodb');
const puppeteer = require('/tmp/pp/node_modules/puppeteer-core');
const wait = ms => new Promise(r => setTimeout(r, ms));
const root = __dirname;
(async () => {
  const mongo = await MongoClient.connect('mongodb://127.0.0.1:27029/?directConnection=true');
  const db = mongo.db('master');
  const targetId = new ObjectId();
  const sourceIds = Array.from({length: 12}, () => new ObjectId());
  const marker = 'REFCHECK' + targetId.toHexString();
  let browser;
  try {
    const target = await db.collection('contactDetailInstances').findOne({endDate:null});
    const source = await db.collection('naturalEntityInstances').findOne({endDate:null});
    assert(target && source);
    const clone = (original, id) => {
      const doc = BSON.deserialize(BSON.serialize(original));
      doc._id = id;
      delete doc.taskSummary;
      delete doc.endDate;
      doc.containerId = null;
      doc.processId = null;
      doc.sinergiaParentId = null;
      doc.sinergiaAncestors = [];
      doc.data.itemId = doc.data.jcrUUID = id.toHexString();
      doc.data.workflow = null;
      doc.data.title = marker;
      doc.data.repr = {it: marker, en: marker};
      doc.data.sinergiaFileAsset = {};
      return doc;
    };
    const t = clone(target, targetId);
    t.data.note = marker;
    t.data.value = marker;
    await db.collection('contactDetailInstances').insertOne(t);
    await db.collection('naturalEntityInstances').insertMany(sourceIds.map((id, i) => {
      const s = clone(source, id);
      s.data.firstName = marker;
      s.data.lastName = String(i).padStart(2, '0');
      s.data.title = marker + ' ' + i;
      s.data.contactDetails = [{itemId: targetId.toHexString(), entityName:'contactDetail', title: 'snapshot obsolete'}];
      return s;
    }));
    browser = await puppeteer.launch({executablePath:'/repl/tools/bin/chromium', headless:true,args:['--no-sandbox']});
    const p = await browser.newPage();
    await p.setViewport({width:1400,height:1000});
    const searchResponses = [];
    p.on('response', async r => {
      if (r.url().includes('/search/paged/') && r.request().method() === 'POST') {
        try { searchResponses.push({status:r.status(),body:JSON.parse(r.request().postData()),response:await r.json()}); } catch {}
      }
    });
    await p.goto('http://127.0.0.1:5000/',{waitUntil:'networkidle2'});
    await p.waitForSelector('input');
    const inputs = await p.$$('input');
    await inputs[0].type(process.env.SINERGIA_E2E_FULL_USER);
    await inputs[1].type(process.env.SINERGIA_E2E_FULL_PASSWORD);
    await p.evaluate(() => [...document.querySelectorAll('button')].find(e => /ENTRA/i.test(e.textContent)).click());
    await wait(9000);
    await p.evaluate(() => [...document.querySelectorAll('a,button,span')].filter(e => e.textContent.trim()==='Ricerca').pop().click());
    await p.waitForSelector('#sp-reference',{timeout:30000});
    await p.click('#sp-reference'); await wait(500);
    await p.evaluate(() => {
      const option = [...document.querySelectorAll('mat-option')].find(e=>e.textContent.trim()==='Recapiti');
      if (!option) throw Error('Reference destination missing');
      option.click();
    });
    const field = '.sp-section:last-of-type input[data-field="note"]';
    await p.waitForSelector(field); await p.type(field,marker);
    await p.screenshot({path:root+'/reference-search-desktop.png'});
    await p.evaluate(()=>document.querySelector('button.sp-btn--primary').click());
    await p.waitForSelector('.search-results__tab',{timeout:30000}); await wait(6000);
    await p.evaluate(() => [...document.querySelectorAll('.search-results__tab')].find(e=>e.textContent.includes('Persone Fisiche')).click());
    await wait(6000);
    const tab = await p.$eval('.search-results__tab.is-active',e=>e.textContent);
    assert.match(tab,/\b12\b/);
    const responses = () => searchResponses.filter(r=>r.body.filters?.some(f=>f.fieldName==='sinergiaReferenceSearch'));
    const totals = responses().filter(r=>r.body.countOnly);
    assert(totals.some(r=>r.status===200 && r.response.data?.naturalEntity===12),'exact fixture count');
    const rows = responses().filter(r=>!r.body.countOnly && r.body.entityList?.includes('naturalEntity'));
    // collectionName may be used instead of entityList, so also inspect returned identities.
    const fixturePages = responses().filter(r=>!r.body.countOnly && Array.isArray(r.response.data))
      .map(r=>r.response.data.map(x=>x.data?.itemId)).filter(ids=>ids.some(id=>sourceIds.some(s=>s.toHexString()===id)));
    assert(fixturePages.length > 0, 'fixture rows returned');
    assert(fixturePages.every(ids=>ids.every(id=>sourceIds.some(s=>s.toHexString()===id))), 'no unrelated rows');
    await p.click('button[aria-label="Pagina successiva"]');
    await wait(4000);
    const allIds = responses().filter(r=>!r.body.countOnly && Array.isArray(r.response.data))
      .flatMap(r=>r.response.data.map(x=>x.data?.itemId))
      .filter(id=>sourceIds.some(s=>s.toHexString()===id));
    assert.equal(new Set(allIds).size, 12, 'all 12 fixture rows across pages');
    await p.screenshot({path:root+'/reference-results-desktop.png'});
    const chip = await p.$eval('.search-results__chip',e=>e.textContent);
    assert(chip.includes(marker));
    await p.setViewport({width:390,height:844}); await wait(700);
    const dimensions = await p.$eval('.search-results__chip',e=>({width:e.getBoundingClientRect().width,view:innerWidth}));
    assert(dimensions.width<=dimensions.view, 'reference summary fits mobile viewport');
    await p.screenshot({path:root+'/reference-results-mobile.png'});
    await p.setViewport({width:1400,height:1000});
    await p.goBack(); await p.waitForSelector(field,{timeout:30000});
    assert.equal(await p.$eval(field,e=>e.value),marker);
    await p.evaluate(()=>[...document.querySelectorAll('button.sp-btn')].find(e=>e.textContent.trim()==='Azzera').click());
    assert.equal(await p.$eval('#sp-reference',e=>e.textContent.trim()),'Nessuna');
    console.log(JSON.stringify({isolatedTargets:1,isolatedSources:12,count:12,returnedOnlyFixtureRows:true,
      summary:true,restore:true,reset:true,mobileSummaryFits:true}));
  } finally {
    if (browser) await browser.close();
    await db.collection('contactDetailInstances').deleteOne({_id:targetId});
    await db.collection('naturalEntityInstances').deleteMany({_id:{$in:sourceIds}});
    assert.equal(await db.collection('naturalEntityInstances').countDocuments({_id:{$in:sourceIds}}),0);
    console.log('Temporary fixture cleanup verified');
    await mongo.close();
  }
})().catch(e=>{console.error(e.message);process.exitCode=1});
