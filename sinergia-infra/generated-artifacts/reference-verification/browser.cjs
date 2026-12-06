const assert = require('node:assert/strict');
const fs = require('node:fs');
const crypto = require('node:crypto');
const puppeteer = require('/tmp/pp/node_modules/puppeteer-core');
const {MongoClient, BSON} = require('../../sinergia-infra/node_modules/mongodb');
const pause = ms => new Promise(resolve => setTimeout(resolve, ms));
const output = __dirname;
(async () => {
  const mongo = await MongoClient.connect('mongodb://127.0.0.1:27029/?directConnection=true');
  const db = mongo.db('master');
  const fingerprint = async () => {
    const hash = crypto.createHash('sha256');
    for (const name of ['contactDetailInstances', 'naturalEntityInstances']) {
      for await (const doc of db.collection(name).find({}).sort({_id:1})) hash.update(BSON.serialize(doc));
    }
    return hash.digest('hex');
  };
  const before = await fingerprint();
  let browser;
  const report = {viewports:[], recordsUnchanged:false, errors:[]};
  try {
    browser = await puppeteer.launch({executablePath:'/repl/tools/bin/chromium',headless:true,args:['--no-sandbox']});
    const page = await browser.newPage();
    const requests = [];
    page.on('pageerror', e => report.errors.push(e.message));
    page.on('response', async r => {
      if (r.url().includes('/search/paged/') && r.request().method()==='POST') {
        try { requests.push({status:r.status(), request:JSON.parse(r.request().postData()), response:await r.json()}); } catch {}
      }
    });
    await page.setViewport({width:1400,height:1000});
    await page.goto('http://127.0.0.1:5000/', {waitUntil:'networkidle2'});
    await page.waitForSelector('input');
    const inputs = await page.$$('input');
    await inputs[0].type(process.env.SINERGIA_E2E_FULL_USER);
    await inputs[1].type(process.env.SINERGIA_E2E_FULL_PASSWORD);
    await page.evaluate(() => [...document.querySelectorAll('button')].find(e=>/ENTRA/i.test(e.textContent)).click());
    await pause(9000);
    for (const width of [1400,390]) {
      await page.setViewport({width,height:width===390?844:1000});
      await page.evaluate(() => [...document.querySelectorAll('a,button,span')].filter(e=>e.textContent.trim()==='Ricerca').pop().click());
      await page.waitForSelector('#sp-reference',{timeout:30000});
      await page.evaluate(() => [...document.querySelectorAll('button.sp-btn')].find(e=>e.textContent.trim()==='Azzera').click());
      await page.click('#sp-reference'); await pause(400);
      await page.evaluate(() => [...document.querySelectorAll('mat-option')].find(e=>e.textContent.trim()==='Recapiti').click());
      const field = '.sp-section:last-of-type input[data-field="note"]';
      await page.waitForSelector(field);
      const start = requests.length;
      await page.evaluate(()=>document.querySelector('button.sp-btn--primary').click());
      await page.waitForSelector('.search-results__tab',{timeout:30000});
      await pause(5000);
      await page.evaluate(() => [...document.querySelectorAll('.search-results__tab')].find(e=>e.textContent.includes('Persone Fisiche')).click());
      await pause(5000);
      const calls = requests.slice(start).filter(r=>r.request.filters?.some(f=>f.fieldName==='sinergiaReferenceSearch'));
      assert(calls.length>0);
      assert(calls.every(r=>r.status===200),'reference search HTTP success');
      const count = calls.find(r=>r.request.countOnly && typeof r.response.data?.naturalEntity==='number')?.response.data.naturalEntity;
      assert.equal(typeof count,'number','count response');
      const rows = calls.filter(r=>!r.request.countOnly && Array.isArray(r.response.data))
        .map(r=>r.response.data).find(items=>items.length && items.every(x=>x.data?.entityName==='naturalEntity'));
      assert(rows,'natural entity rows rendered');
      assert.equal(rows.length,Math.min(count,10),'first page/count agreement');
      const tab = await page.$eval('.search-results__tab.is-active',e=>e.textContent);
      assert(tab.includes(String(count)), 'displayed tab count');
      assert(calls.some(r=>r.request.filters.find(f=>f.fieldName==='sinergiaReferenceSearch').value.criteria.length===0),'empty criteria');
      const dimensions = await page.$eval('.search-results__chip',e=>({chip:Math.round(e.getBoundingClientRect().width),document:document.documentElement.scrollWidth,viewport:innerWidth}));
      assert(dimensions.chip<=width,'summary fits viewport');
      await page.screenshot({path:`${output}/results-${width}.png`});
      await page.goBack();
      await page.waitForSelector(field,{timeout:30000});
      assert((await page.$eval('#sp-reference',e=>e.textContent)).includes('Recapiti'),'restored destination');
      await page.type(field,'e');
      const criterionStart = requests.length;
      await page.evaluate(()=>document.querySelector('button.sp-btn--primary').click());
      await page.waitForSelector('.search-results__tab',{timeout:30000});
      await pause(6000);
      const criteriaCalls=requests.slice(criterionStart).filter(r=>r.request.filters?.some(f=>f.fieldName==='sinergiaReferenceSearch'));
      assert(criteriaCalls.length>0);
      assert(criteriaCalls.every(r=>r.status===200),'criterion requests success');
      assert(criteriaCalls.some(r=>r.request.filters.find(f=>f.fieldName==='sinergiaReferenceSearch').value.criteria.some(c=>c.fieldName==='data.note'&&c.value==='e')),'criterion forwarded');
      const chip=await page.$eval('.search-results__chip',e=>e.textContent);
      assert(chip.includes('e'),'criterion summary');
      await page.goBack(); await page.waitForSelector(field,{timeout:30000});
      assert.equal(await page.$eval(field,e=>e.value),'e','restored criterion');
      await page.evaluate(()=>[...document.querySelectorAll('button.sp-btn')].find(e=>e.textContent.trim()==='Azzera').click());
      assert.equal(await page.$eval('#sp-reference',e=>e.textContent.trim()),'Nessuna');
      report.viewports.push({width,emptyCriteria:true,criterion:true,count,rows:rows.length,summary:true,restore:true,reset:true,dimensions});
    }
  } finally {
    if(browser) await browser.close();
    report.recordsUnchanged=(before===await fingerprint());
    await mongo.close();
    fs.writeFileSync(`${output}/browser-report.json`,JSON.stringify(report,null,2));
  }
  assert(report.recordsUnchanged,'application records unchanged');
  assert.equal(report.errors.length,0,'no browser errors');
  console.log(JSON.stringify(report));
})().catch(e=>{console.error(e.message);process.exitCode=1});
