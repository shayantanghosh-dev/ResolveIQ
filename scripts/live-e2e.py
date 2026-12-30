"""Opt-in production smoke tests. Synthetic data only, no load or owner credentials."""
import os, json, re, secrets
from pathlib import Path
from playwright.sync_api import sync_playwright, expect

RESULTS=[]
FAILURES=[]
BASE=os.environ["QA_LIVE_BASE"].rstrip("/")
WIDTHS=(1440,768,390,320)
def record(name, status, **details):
    result={"check":name,"status":status,**details}
    RESULTS.append(result)
    print(json.dumps(result,ensure_ascii=True),flush=True)
    if status=="FAIL": FAILURES.append(name)
def step(name, fn):
    try:
        fn()
        record(name,"PASS")
        return True
    except Exception as e:
        # Do not emit actual form contents, account passwords, cookies or raw responses.
        record(name,"FAIL",error=str(e).split("Call log:")[0][:320])
        return False
def wait_ready(page):
    # Allow layout/fonts and lazy view transition to settle; not a load benchmark.
    page.wait_for_timeout(350)
def layout(page,name):
    for width in WIDTHS:
        page.set_viewport_size({"width":width,"height":900})
        wait_ready(page)
        r=page.evaluate("""() => {
          const root=document.documentElement;
          const overflow=[];
          if(root.scrollWidth>root.clientWidth+2){
            for(const el of document.querySelectorAll('body *')){
              const r=el.getBoundingClientRect(),s=getComputedStyle(el);
              if(r.width && r.height && r.right>root.clientWidth+2 && s.display!=='none' && s.position!=='fixed'){
                 if(overflow.length<6) overflow.push(el.tagName+'.'+String(el.className?.baseVal||el.className||'').slice(0,90));
              }
            }
          }
          return {viewport: root.clientWidth,scrollWidth:root.scrollWidth,overflow};
        }""")
        record(f"{name} / {width}px","PASS" if r["scrollWidth"]<=r["viewport"]+2 else "FAIL",**r)
    page.set_viewport_size({"width":1440,"height":900})
def go(page,path):
    response=page.goto(BASE+path,wait_until="domcontentloaded",timeout=120000)
    assert response and response.status<400, f"Navigation HTTP {response.status if response else 'no response'}"
def button(page,name):
    return page.get_by_role("button",name=name,exact=True)
def heading(page,name):
    expect(page.get_by_role("heading",name=name,exact=True).first).to_be_visible(timeout=120000)
def unique():
    return "qa_"+secrets.token_hex(5), "Qa-"+secrets.token_urlsafe(18)+"!"
def main(run):
    with sync_playwright() as p:
        browser=p.chromium.launch()
        context=browser.new_context(viewport={"width":1440,"height":900},accept_downloads=True)
        page=context.new_page()
        page.set_default_timeout(25000)
        crash=[]
        page.on("pageerror",lambda error:crash.append(str(error)[:180]))
        try: run(page)
        except Exception as e:
            record("journey","FAIL",error=str(e).split("Call log:")[0][:320],url=page.url.split("?")[0],message=page.locator("#message,#workspaceBoot").all_text_contents()[:2])
        if crash: record("Uncaught browser exceptions","FAIL",count=len(crash),messages=crash[:5])
        else: record("Uncaught browser exceptions","PASS")
        context.close()
        browser.close()
    Path("live-e2e-report.json").write_text(json.dumps({"results":RESULTS,"failures":FAILURES},indent=2))
    print(json.dumps({"checks":len(RESULTS),"failures":FAILURES}),flush=True)
    if FAILURES: raise SystemExit(1)

def run(page):
    user,password=unique()
    go(page,"/login.html")
    expect(page.locator("#login")).to_be_enabled(timeout=120000)
    layout(page,"Sign in")
    go(page,"/signup.html")
    expect(page.locator("#login")).to_be_enabled(timeout=120000)
    layout(page,"Registration")
    if os.getenv("QA_SIGNUP")=="1":
        page.locator('[name=username]').fill(user)
        page.locator('#passwordInput').fill(password)
        page.locator('#confirmPassword').fill(password)
        button(page,"Create employee account").click()
        page.wait_for_url("**/login.html?registered",timeout=120000)
        expect(page.locator("#message")).to_contain_text("Account created",timeout=120000)
        record("Create disposable employee","PASS")
        expect(page.locator("[name=username]")).not_to_have_value("")
        page.locator("#passwordInput").fill(password)
        expect(page.locator("#login")).to_be_enabled(timeout=120000)
        page.locator("#passwordInput").press("Enter",timeout=120000)
        record("Submit registered credentials","PASS")
    else:
        go(page,"/login.html")
        expect(page.locator("#login")).to_be_enabled(timeout=120000)
        page.locator("#tryDemo").click()
    heading(page,"My support requests")
    expect(page.locator("#loadingOverlay")).to_be_hidden(timeout=120000)
    record("Employee sign in","PASS")
    layout(page,"Employee overview")
    page.set_viewport_size({"width":390,"height":900})
    toggle=page.locator("#menuToggle")
    toggle.click()
    expect(toggle).to_have_attribute("aria-expanded","true")
    page.keyboard.press("Escape")
    expect(toggle).to_have_attribute("aria-expanded","false")
    expect(toggle).to_be_focused()
    record("Keyboard dismisses mobile navigation and restores focus","PASS")
    page.set_viewport_size({"width":1440,"height":900})
    for ident,name in [("tickets","My tickets"),("sla","SLA Policies")]:
        loc=page.locator(f'[data-page="{ident}"]')
        if loc.is_visible():
            loc.click()
            heading(page,name)
            layout(page,name)
        else: record(name,"SKIP",reason="Not available for current role")
    page.locator('[data-page="overview"]').click()
    page.locator("#createTicketButton").click()
    expect(page.locator("#createTicketModal")).to_be_visible()
    layout(page,"Create ticket modal")
    title="QA synthetic ticket "+secrets.token_hex(3)
    page.locator("#ticketTitle").fill(title)
    page.locator("#ticketDescription").fill("Synthetic portfolio QA; no real incident or user.")
    page.locator("#ticketCategory").select_option(index=1)
    page.locator("#ticketPriority").select_option(index=1)
    with page.expect_response(lambda r: r.request.method=="POST" and "/api/tickets" in r.url,timeout=120000) as created:
        page.locator("#submitTicketButton").click()
    assert created.value.ok, f"Ticket creation HTTP {created.value.status}"
    expect(page.locator("#createTicketModal")).to_be_hidden(timeout=120000)
    page.locator('[data-page="tickets"]').click()
    row=page.locator("#ticketsTableBody tr").filter(has_text=title)
    expect(row).to_be_visible(timeout=120000)
    record("Create synthetic employee ticket","PASS")
    row.get_by_role("button",name="View",exact=True).click()
    expect(page.locator("#ticketDetailsPanel")).to_be_visible(timeout=120000)
    heading(page,"Audit History")
    layout(page,"Ticket details")
    page.keyboard.press("Escape")
    expect(page.locator("#ticketDetailsPanel")).to_be_hidden()
    button(page,"Account settings").click()
    heading(page,"Account settings")
    layout(page,"Account settings")
    expect(page.get_by_role("heading",name="User management")).to_be_hidden()
    record("Non-admin cannot see user management","PASS")
    page.locator("#logout").click()
    page.wait_for_url("**/login.html*",timeout=120000)
    record("Logout","PASS")
    go(page,"/index.html")
    expect(page.locator("#login")).to_be_visible(timeout=120000)
    record("Protected workspace redirects signed-out user","PASS")

if __name__=="__main__": main(run)
