using Boa.Constrictor.Screenplay;
using Boa.Constrictor.Selenium;
using Dokimion.Pages;
using OpenQA.Selenium;
using OpenQA.Selenium.Interactions;

namespace Dokimion.Interactions
{
    internal class DeleteTestCase : ITask
    {

        private IWebDriver driver;

        private DeleteTestCase(IWebDriver driver)
        {
            this.driver = driver;
        }

        public static DeleteTestCase For(IWebDriver driver) => new DeleteTestCase(driver);

        public void PerformAs(IActor Actor)
        {
            UserActions userActions = new UserActions();

            // Same react-error-overlay hazard as DeleteLaunch.cs: a stray runtime error (this
            // page also renders TinyMCE editors) can leave an undismissable full-page overlay
            // eating clicks. Remove it directly rather than reloading (reload isn't reliable on
            // this view) — see DeleteLaunch.cs for why this DOM query is safe.
            ((IJavaScriptExecutor)driver).ExecuteScript(
                "Array.from(document.body.children).forEach(function (el) {" +
                "  if (el.tagName === 'IFRAME' && getComputedStyle(el).position === 'fixed') el.remove();" +
                "});");

            Actor.WaitsUntil(Appearance.Of(TestCases.RemoveTestCase), IsEqualTo.True(), timeout: 60);
            userActions.LogConsoleMessage("Click on the Remove Testcase button");

            Actions actions = new Actions(driver);
            userActions.LogConsoleMessage("Entered here to scroll with Hover");
            //scoll to the bottom
            actions.SendKeys(Keys.PageDown).Pause(TimeSpan.FromSeconds(1)).Build().Perform();

            // Headless, the native click on "Remove Testcase" is occasionally dropped (seen in TC09's
            // cleanup after a long editor session), so the confirmation modal never opens and a single
            // 45s wait fails the test, and because this usually runs in a finally, it masks the
            // body's real result. Retry the click until the modal appears: native first, then JS clicks
            // (which can't be dropped or intercepted the same way).
            const int removeAttempts = 3;
            for (int attempt = 1; ; attempt++)
            {
                if (attempt == 1)
                    Actor.AttemptsTo(Click.On(TestCases.RemoveTestCase));
                else
                    userActions.JsClick(Actor, driver, TestCases.RemoveTestCase);

                try
                {
                    Actor.WaitsUntil(Appearance.Of(TestCases.RemoveTestCaseButton), IsEqualTo.True(), timeout: 15);
                    break;
                }
                catch (WaitingException<bool>) when (attempt < removeAttempts)
                {
                    userActions.LogConsoleMessage($"Remove confirmation modal did not open (attempt {attempt}/{removeAttempts}); clicking Remove again");
                }
            }

            userActions.LogConsoleMessage("Click on the Remove Testcase button on confirmation box");
            Actor.AttemptsTo(Hover.Over(TestCases.RemoveTestCaseButton));
            Actor.AttemptsTo(Click.On(TestCases.RemoveTestCaseButton));

            // Deleting a test case triggers a full page reload to the test-case list (the detail
            // view, and its Remove button, disappear). Wait for that reload to fully land before
            // returning — otherwise it bleeds into the next test, where the project nav re-renders
            // mid-step and a click on it races a NoSuchElement. After the detail is gone, wait for
            // the project nav (restored by TestCases' onProjectChange) so the next test is stable.
            userActions.LogConsoleMessage("Wait for the delete reload to settle");
            // Use Count (FindElements) rather than Appearance (get_Displayed) here: during the delete
            // reload the Remove button's node is being detached, and calling get_Displayed on a node
            // mid-detach throws "Node ... does not belong to the document" (a -32000 WebDriverException
            // Boa does not retry). Counting matches never touches get_Displayed, so a gone/detaching
            // element simply counts as 0.
            Actor.WaitsUntil(Count.Of(TestCases.RemoveTestCase), IsEqualTo.Value(0), timeout: 60);
            Actor.WaitsUntil(Appearance.Of(Header.TestCases), IsEqualTo.True(), timeout: 60);
        }

    }
}
