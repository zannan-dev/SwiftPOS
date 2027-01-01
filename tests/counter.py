from playwright.sync_api import sync_playwright
from pathlib import Path
with sync_playwright() as p:
 b=p.chromium.launch(executable_path='/usr/bin/google-chrome',args=['--no-sandbox'])
 for w,h in [(1366,768),(360,740),(800,600)]:
  t=b.new_page(viewport={'width':w,'height':h}); t.set_default_timeout(5000);t.on('pageerror',lambda e:print(e));t.goto(Path('app/src/main/assets/SwiftPOS.html').resolve().as_uri())
  t.locator('.tile').first.click();t.keyboard.press('F2');t.fill('#search','PUF-001');t.keyboard.press('Enter');assert t.evaluate('sum()')==3700
  t.screenshot(path=f'counter-{w}.png')
  t.keyboard.press('F4');t.fill('#cash','5');assert t.is_disabled('#confirmPay');t.fill('#cash','100');t.click('#confirmPay');t.get_by_text('New sale').click();t.reload();t.get_by_text('Receipts',exact=True).first.click();t.click('.list');t.get_by_text('Refund',exact=True).click();t.get_by_text('Confirm full demo refund').click();assert t.evaluate('db.items[5].stock')==3
  t.click('nav button:nth-of-type(2)');t.click('.list >> nth=0');t.fill('#price','17');t.click('#editor button');assert t.evaluate('db.items[0].p')==1700
  t.click('nav button:nth-of-type(4)');t.fill('#shop','Tea Shop');t.get_by_text('Save settings').click();assert t.evaluate('db.shop')=='Tea Shop'
  print(w,'passed')
