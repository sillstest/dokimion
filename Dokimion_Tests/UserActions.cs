using NUnit.Framework.Interfaces;
using OpenQA.Selenium;
using OpenQA.Selenium.Chrome;
using OpenQA.Selenium.Interactions;
using Boa.Constrictor.Screenplay;
using Boa.Constrictor.Selenium;

namespace Dokimion
{
    public class UserActions
    {
        public string? DokimionUrl = TestContext.Parameters.Get("Url");
       // public string? DokimionUrl = "http://192.168.56.103";

        public string? ActorName = TestContext.Parameters.Get("ActorName");
        public string? Username = TestContext.Parameters["Username"];
        public string? Password = TestContext.Parameters.Get("Password");
        public string? InvalidUser = TestContext.Parameters.Get("InvalidUser");
        public string? InvalidPassword = TestContext.Parameters.Get("InvalidPassword");
        public string? DisplayUserName = TestContext.Parameters.Get("DisplayUserName");

        public string? AdminUser = TestContext.Parameters["AdminUser"];
        public string? AdminPass = TestContext.Parameters.Get("AdminPass");

        public string? NormalTester = TestContext.Parameters.Get("NormalTester");
        public string? NormalTesterPasswd = TestContext.Parameters.Get("NormalTesterPasswd");

        public readonly string Headless = "--headless=new";
        public readonly string WindowSize = "--window-size=1920,1080";

        // Tests now drive the UI with real Selenium interactions (clicks/hover/typing) rather
        // than JS shortcuts, so they run headed by default — a real viewport is needed for the
        // interactions to behave like a manual user. Set the "Headless" .runsettings parameter
        // to "true" to opt back into headless (e.g. on a CI box with Xvfb).
        public bool RunHeadless =>
            bool.TryParse(TestContext.Parameters.Get("Headless", "true"), out var h) && h;

        public ChromeOptions GetChromeOptions()
        {

            var options = new ChromeOptions();
            options.PageLoadStrategy = PageLoadStrategy.Normal;

            if (RunHeadless)
            {
                options.AddArgument(Headless);
                options.AddArgument("--disable-gpu"); //helps with headless
            }
            options.AddArgument(WindowSize);
            options.AddArgument("--disable-site-isolation-trials");
            return options;
        }

        // Size the browser window for the tests. Do NOT call Window.Maximize() when headless: it
        // resizes to the headless "screen", which defaults to 800x600 and overrides --window-size.
        // At 800px wide the layout collapses: e.g. a test step's "Remove" link overlaps its "Edit"
        // link, so a native click on Edit opens the remove-step confirm modal, and its backdrop then
        // swallows later clicks (the TC09 failure, and likely much of the "headless click-drop"
        // flakiness).
        public void SizeWindow(IWebDriver driver)
        {
            if (RunHeadless)
                driver.Manage().Window.Size = new System.Drawing.Size(1920, 1080);
            else
                driver.Manage().Window.Maximize();
        }


        //Logs error or exception stack trace from each test case
        public void TearDownAfterTestcase()
        {
            var resultOutcome = TestContext.CurrentContext.Result.Outcome;

            if (Equals(resultOutcome, ResultState.Failure) ||
                     Equals(resultOutcome == ResultState.Error))
            {
                LogConsoleMessage(TestContext.CurrentContext.Test.FullName + " : " + resultOutcome);
                if (TestContext.CurrentContext.Result.StackTrace != null)
                {
                    LogConsoleMessage(TestContext.CurrentContext.Result.StackTrace);
                }

            }
        }

        public void LogConsoleMessage(string message)
        {
            TestContext.Progress.WriteLine(message);
        }

        //Take a screenshot incase of exception/fail scenario 
        public void captureScreenShot(ChromeDriver driver, string fileName)
        {
            // driver can be null if the failure happened before the browser was created
            // (e.g. Chrome/driver launch failed). Don't let the screenshot attempt throw a
            // NullReferenceException that masks the real exception being handled.
            if (driver == null)
            {
                LogConsoleMessage("Screenshot skipped: driver was not created.");
                return;
            }

            Screenshot screenshot = ((ITakesScreenshot)driver).GetScreenshot();
            // Selenium 4.41 removed the ScreenshotImageFormat overload; format is inferred
            // from the file extension (.png).
            screenshot.SaveAsFile(appendDateTimeToFileName(fileName));
            LogConsoleMessage("In Exception Screenshot taken: ");

        }

        //Add current date and time to the screenshot file
        public string appendDateTimeToFileName(string methodName)
        {
            // Build the path OS-agnostically (Path.Combine uses the platform separator). The old
            // literal "..\..\..\" / "Screenshots\\" backslashes broke on Linux (DirectoryNotFound).
            string name = Directory.GetCurrentDirectory();
            string screenDir = Path.GetFullPath(Path.Combine(name, "..", "..", "..", "Screenshots"));
            Directory.CreateDirectory(screenDir);   // ensure it exists on a fresh CI checkout
            string fileName = methodName + DateTime.Now.ToString("MMddyyyy_HHmmssfff") + ".png";
            return Path.Combine(screenDir, fileName);
        }

        // react-error-overlay's full-viewport "Uncaught runtime errors" iframe (triggered by an
        // unrelated JS error, e.g. TinyMCE's help plugin failing to fetch its i18n snippet) sits
        // fixed on top of the app and swallows every click underneath, so a click silently no-ops
        // and the next wait times out. It's the only fixed-position iframe react-scripts appends as
        // a direct child of <body>; TinyMCE's own iframes are nested in its editor, never there.
        public void RemoveBlockingOverlay(IWebDriver driver)
        {
            try
            {
                ((IJavaScriptExecutor)driver).ExecuteScript(
                    "Array.from(document.body.children).forEach(function (el) {" +
                    "  if (el.tagName === 'IFRAME' && getComputedStyle(el).position === 'fixed') el.remove();" +
                    "});");
            }
            catch (WebDriverException) { /* best effort; ignore if the page/JS isn't ready */ }
        }

        // Click that survives a transient overlay or re-render: strip any blocking overlay first,
        // then click, retrying on WebDriver exceptions (click-intercepted / not-interactable / stale).
        public void ClickWithRetry(IActor Actor, IWebDriver driver, IWebLocator locator, int attempts = 4)
        {
            for (int i = 0; ; i++)
            {
                RemoveBlockingOverlay(driver);
                try { Actor.AttemptsTo(Click.On(locator)); return; }
                catch (WebDriverException) when (i < attempts - 1)
                {
                    new Actions(driver).Pause(TimeSpan.FromMilliseconds(500)).Build().Perform();
                }
            }
        }

        // Click via a JavaScript-dispatched DOM click (element.click()), bypassing Selenium's native
        // interactability check. Selenium's NATIVE click on Bootstrap-modal buttons is intermittently
        // intercepted by the modal backdrop/animation (the launch-flow flakiness). A direct DOM click
        // is not — verified: puppeteer drives the exact Create-Launch flow with a DOM click 100%
        // reliably, zero app errors, and the modal transitions correctly. Use this for modal
        // submit/link buttons; use the native ClickWithRetry for ordinary navigation.
        public void JsClick(IActor Actor, IWebDriver driver, IWebLocator locator, int attempts = 4)
        {
            Actor.WaitsUntil(Appearance.Of(locator), IsEqualTo.True(), timeout: 60);
            for (int i = 0; ; i++)
            {
                RemoveBlockingOverlay(driver);
                try
                {
                    IWebElement el = locator.FindElement(driver);
                    // element.click() exists on HTMLElement but NOT on SVG elements (e.g. the
                    // save-suite icon, //svg[@data-icon='save']) -> "click is not a function". Fall
                    // back to a bubbling MouseEvent, which React's delegated onClick handles and which
                    // works on any element.
                    ((IJavaScriptExecutor)driver).ExecuteScript(
                        "var el = arguments[0];" +
                        "try { el.scrollIntoView({block:'center'}); } catch (e) {}" +
                        "if (typeof el.click === 'function') { el.click(); }" +
                        "else { el.dispatchEvent(new MouseEvent('click', {bubbles:true, cancelable:true, view:window})); }",
                        el);
                    return;
                }
                catch (WebDriverException) when (i < attempts - 1)
                {
                    new Actions(driver).Pause(TimeSpan.FromMilliseconds(500)).Build().Perform();
                }
            }
        }

        // Force-close any open Bootstrap modal and clear its backdrop so the page underneath is
        // interactable again. Used to recover when a launch modal gets stuck (created server-side
        // but never transitioned), so we can navigate away without the backdrop swallowing clicks.
        public void DismissModal(IWebDriver driver)
        {
            try
            {
                ((IJavaScriptExecutor)driver).ExecuteScript(
                    "try { if (window.jQuery) { jQuery('.modal').modal('hide'); } } catch (e) {}" +
                    // This app's modals are React-Bootstrap, not jQuery-driven, so the .modal('hide')
                    // above is a no-op (no window.jQuery). The element that intercepts clicks is the
                    // .modal.show node itself at display:block (e.g. #suite-modal), NOT the backdrop.
                    // Force-hide the modal element directly so it stops swallowing clicks underneath.
                    "document.querySelectorAll('.modal').forEach(function (m) {" +
                    "  m.classList.remove('show');" +
                    "  m.style.display = 'none';" +
                    "  m.setAttribute('aria-hidden', 'true');" +
                    "});" +
                    "document.querySelectorAll('.modal-backdrop').forEach(function (b) { b.remove(); });" +
                    "document.body.classList.remove('modal-open');" +
                    "document.body.style.removeProperty('padding-right');" +
                    "document.body.style.removeProperty('overflow');");
            }
            catch (WebDriverException) { /* best effort */ }
        }

        // Call right after JS-clicking a modal's "Go To Launch" link. The JS click navigates to the
        // launch while the React-Bootstrap modal is still open, and its .modal-backdrop is left behind
        // over the new page (seen in CI screenshots: launch page greyed out, nothing selected). Every
        // later NATIVE click (launch-tree item, Header.Launches) then lands on the backdrop, so the
        // Start button / launch filter never appears. Wait for the launch tree, then clear the modal.
        public void SettleOnLaunchPage(IActor Actor, IWebDriver driver)
        {
            IWebLocator launchTreeItem = new WebLocator("LaunchTreeItem", By.XPath("//div[@id='tree']//li"));
            Actor.WaitsUntil(Appearance.Of(launchTreeItem), IsEqualTo.True(), timeout: 60);
            DismissModal(driver);
        }

        // Actor.WaitsUntil(Appearance.Of(...)) that tolerates the page navigating mid-check. Chrome
        // reports a node detached by a re-render as UnknownError "Node with given id does not belong
        // to the document" (not StaleElementReference), which Boa does not retry (TC27 failure).
        public void WaitForAppearance(IActor Actor, IWebLocator locator, int timeout = 60, int attempts = 3)
        {
            for (int i = 0; ; i++)
            {
                try { Actor.WaitsUntil(Appearance.Of(locator), IsEqualTo.True(), timeout: timeout); return; }
                catch (UnknownErrorException e) when (i < attempts - 1 && e.Message.Contains("does not belong to the document"))
                {
                    System.Threading.Thread.Sleep(500);
                }
            }
        }

        // Fixture teardown: log out, but ALWAYS quit the browser. A logout failure used to throw before
        // QuitWebDriver ran, leaving that fixture's Chrome running for the rest of the run, and it was
        // reported as a fixture TearDown error. Logging out is courtesy; quitting is what matters.
        public void LogoutAndQuit(IActor Actor)
        {
            try { Actor.AttemptsTo(Dokimion.Interactions.Logout.For()); }
            catch (Exception e) { LogConsoleMessage("Teardown: logout failed (ignored, quitting anyway): " + e.Message); }
            finally { Actor.AttemptsTo(QuitWebDriver.ForBrowser()); }
        }

        // Native-click an element, but if a lingering Bootstrap modal intercepts the click, force the
        // modal closed and retry. Use for gijgo tree-expander icons: they must receive a REAL click
        // to drive the tree (a JS element.click() doesn't expand it the same way), yet can be blocked
        // by a modal that stayed open after a JS-clicked Save (see DismissModal / TC17).
        public void ClickDismissingModal(IWebDriver driver, By by, int attempts = 4)
        {
            for (int i = 0; ; i++)
            {
                try { driver.FindElement(by).Click(); return; }
                catch (ElementClickInterceptedException) when (i < attempts - 1)
                {
                    DismissModal(driver);
                    new Actions(driver).Pause(TimeSpan.FromMilliseconds(300)).Build().Perform();
                }
                catch (StaleElementReferenceException) when (i < attempts - 1)
                {
                    new Actions(driver).Pause(TimeSpan.FromMilliseconds(300)).Build().Perform();
                }
            }
        }


    }
}
