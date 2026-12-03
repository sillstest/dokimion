using Boa.Constrictor.Screenplay;
using OpenQA.Selenium;

namespace Dokimion.Interactions
{
    internal class WriteToIframe : ITask
    {

        public IWebDriver driver;
        public int FrameNum { get; }
        public string Data { get; }
        // Optional id of a container (e.g. "steps-1-form") to scope the editor search to. When null,
        // FrameNum indexes every TinyMCE editor on the page.
        public string? ContainerId { get; }

        private WriteToIframe(IWebDriver driver, int frameNum, string data, string? containerId = null)
        {
            this.driver = driver;
            this.FrameNum = frameNum;
            this.Data = data;
            this.ContainerId = containerId;
        }

        public static WriteToIframe For(IWebDriver driver, int frameNum, string data) =>
          new WriteToIframe(driver, frameNum, data);

        // Write into the Nth editor INSIDE the element with the given id (0 = first editor in it).
        // Prefer this when editing an existing step: a page-wide index depends on which hidden
        // edit forms happen to be rendered, so it can silently land on the wrong editor.
        public static WriteToIframe InContainer(IWebDriver driver, string containerId, int editorIndex, string data) =>
          new WriteToIframe(driver, editorIndex, data, containerId);


        public void PerformAs(IActor actor)
        {
            UserActions userActions = new UserActions();

            // Enter editor text via TinyMCE's own setContent API. This is the one place we
            // can't drive as a user: real keyboard input (element.SendKeys / Actions.SendKeys)
            // into the contenteditable iframe body does not register with TinyMCE through
            // WebDriver, so the step saved empty. Everything else in these tests is still driven
            // by real clicks/hover/menus. Target the Nth editor by its content iframe
            // (title='Rich Text Area'); TinyMCE names that iframe "<editorId>_ifr" and the
            // `tinymce` global lives on the main window, so no frame switch is needed.
            //
            // Wait until the editor is fully INITIALIZED, then confirm the content stuck. Every step
            // save re-keys the steps, so React remounts their editors and TinyMCE re-initialises them
            // asynchronously. A setContent issued before init completes is overwritten by the editor's
            // initialValue, so the subsequent Save persisted the OLD text (TC09: 'UPD' never appeared).
            string xpath = ContainerId == null
                ? "//iframe[@title='Rich Text Area']"
                : $"//*[@id='{ContainerId}']//iframe[@title='Rich Text Area']";

            userActions.LogConsoleMessage("Set data in the editor: " + Data);
            DateTime deadline = DateTime.UtcNow.AddSeconds(30);
            string lastState = "not attempted";
            while (true)
            {
                try
                {
                    var editorFrames = driver.FindElements(By.XPath(xpath));
                    if (editorFrames.Count > this.FrameNum)
                    {
                        string iframeId = editorFrames[this.FrameNum].GetAttribute("id")!;
                        string editorId = iframeId.EndsWith("_ifr")
                            ? iframeId.Substring(0, iframeId.Length - "_ifr".Length)
                            : iframeId;

                        object? result = ((IJavaScriptExecutor)driver).ExecuteScript(
                            "var ed = window.tinymce && window.tinymce.get(arguments[0]);" +
                            "if (!ed || !ed.initialized) return 'not-initialized';" +
                            "ed.setContent(arguments[1]); ed.fire('change');" +
                            "return ed.getContent().indexOf(arguments[2]) >= 0 ? 'ok' : 'not-applied';",
                            editorId, Data, Data.Trim());
                        lastState = result?.ToString() ?? "null";
                        if (lastState == "ok") return;
                    }
                    else
                    {
                        lastState = $"only {editorFrames.Count} editor(s) found";
                    }
                }
                catch (StaleElementReferenceException) { lastState = "stale"; }

                if (DateTime.UtcNow > deadline)
                    throw new WebDriverException(
                        $"Could not write '{Data}' to editor #{FrameNum} ({xpath}) within 30s: {lastState}");
                Thread.Sleep(500);
            }
        }

    }
}
