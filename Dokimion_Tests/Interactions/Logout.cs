using Dokimion.Pages;
using Boa.Constrictor.Screenplay;
using Boa.Constrictor.Selenium;

namespace Dokimion.Interactions
{
    internal class Logout : ITask
    {

        private Logout() { }

        public static Logout For() => new Logout();

        public void PerformAs(IActor actor)
        {
            // Open the user dropdown, then click Log out. Headed, clicking the toggle opens the
            // Bootstrap menu so the link becomes displayed and clickable — a real user flow.
            actor.WaitsUntil(Appearance.Of(Header.UserInfo), IsEqualTo.True(), timeout: 60);

            // Headless in CI the toggle click was sometimes dropped (or landed on a leftover modal
            // backdrop), so the menu never opened and this waited 60s for 'Log out' (AttributeTests
            // teardown). Clear any modal, then retry the toggle - native first, then a JS click.
            var driver = actor.Using<BrowseTheWeb>().WebDriver;
            var userActions = new UserActions();
            userActions.DismissModal(driver);
            const int attempts = 3;
            for (int attempt = 1; ; attempt++)
            {
                if (attempt == 1) actor.AttemptsTo(Click.On(Header.UserInfo));
                else userActions.JsClick(actor, driver, Header.UserInfo);
                try
                {
                    actor.WaitsUntil(Appearance.Of(Header.LogoutLink), IsEqualTo.True(), timeout: 15);
                    break;
                }
                catch (WaitingException<bool>) when (attempt < attempts) { }
            }
            actor.AttemptsTo(Click.On(Header.LogoutLink));
        }
    }
}
