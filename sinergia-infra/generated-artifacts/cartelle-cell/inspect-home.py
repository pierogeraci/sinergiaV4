import os, json
from playwright.sync_api import sync_playwright

with sync_playwright() as p:
    browser = p.chromium.launch(executable_path='/repl/tools/bin/chromium', headless=True, args=['--no-sandbox'])
    page = browser.new_page(viewport={'width': 1000, 'height': 800})
    summaries = []
    def response(r):
        if 'entityTypes' not in r.request.headers and 'entitytypes' not in r.request.headers:
            return
        try:
            data = r.json().get('data', [])
            if not isinstance(data, list):
                return
            for entity in data:
                if not isinstance(entity, dict) or 'entityComponentList' not in entity:
                    continue
                columns = [{
                    'name': c.get('name'),
                    'type': c.get('type'),
                    'table': c.get('entityComponentTableConfig')
                } for c in entity.get('entityComponentList', []) if c.get('name') == 'folders']
                summaries.append({'entity': entity.get('name'), 'columns': columns})
        except Exception:
            pass
    page.on('response', response)
    base = 'https://' + os.environ['REPLIT_DEV_DOMAIN']
    page.goto(base)
    page.locator('sinergia-widget-login input').first.fill(os.environ['SINERGIA_E2E_FULL_USER'])
    page.locator('sinergia-widget-login input[type=password]').fill(os.environ['SINERGIA_E2E_FULL_PASSWORD'])
    page.locator('sinergia-widget-login button[mat-flat-button]').click()
    page.wait_for_selector('sinergia-widget-login', state='detached', timeout=45000)
    page.wait_for_timeout(5000)
    def column_check():
        return page.locator('sinergia-widget-entity').evaluate_all("""widgets => widgets.map(w => {
          const th = [...w.querySelectorAll('th')].find(e => e.innerText.trim() === 'Cartelle');
          if (!th) return {folders: false};
          const cell = w.querySelector('td.mat-column-folders');
          const scrollers = [];
          for(let p=th.parentElement;p;p=p.parentElement) {
            if(p.scrollWidth > p.clientWidth + 10) scrollers.push({tag:p.tagName,cls:p.className,width:p.clientWidth,scrollWidth:p.scrollWidth});
          }
          const r=th.getBoundingClientRect();
          return {folders:true,left:r.left,right:r.right,viewport:innerWidth,scrollers,cellText:cell?.innerText,
            hasFolderComponent:!!cell?.querySelector('sinergia-folders-cell')};
        })""")
    print(json.dumps({'home': column_check()}, ensure_ascii=False))
    page.locator('th').filter(has_text='Cartelle').first.scroll_into_view_if_needed()
    page.screenshot(path='generated-artifacts/cartelle-cell/home-before.jpg', full_page=True)
    page.get_by_role('button', name='Ricerca', exact=True).click()
    page.get_by_role('combobox', name='Entità', exact=True).click()
    page.get_by_role('option', name='Documenti interni', exact=True).click()
    page.get_by_role('button', name='Cerca', exact=True).click()
    page.wait_for_timeout(5000)
    print(json.dumps({'search':column_check()}, ensure_ascii=False))
    folders = page.locator('th').filter(has_text='Cartelle')
    if folders.count():
        folders.first.scroll_into_view_if_needed()
        page.screenshot(path='generated-artifacts/cartelle-cell/search-folders.jpg', full_page=True)
    page.get_by_role('button', name='Profilo', exact=True).click()
    page.locator('sinergia-widget-profile button[mat-flat-button]').click()
    browser.close()
