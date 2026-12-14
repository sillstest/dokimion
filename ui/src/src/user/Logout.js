import React, { useEffect, useState } from "react";
import Backend, { getApiBaseUrl } from "../services/backend";

// "Log out" lands here. A browser that came through the AWS load balancer sign-in gets the SSO
// logout: it is told what is (and is not) signed out, then submits a form to user/sso-logout, which
// ends the Dokimion session, expires the load balancer's cookies and redirects to the platform's
// logout (ending on the AWS access portal). Anyone else (e.g. the admin through a port-forward) is
// logged out the password way, as before.
function passwordLogout() {
  Backend.delete("user/logout")
    .catch(error => console.log(error))
    .finally(() => {
      window.location = "/auth";
    });
}

function Logout() {
  const [sso, setSso] = useState(false);

  useEffect(() => {
    Backend.get("user/sso-status")
      .then(status => {
        if (status.albSignIn === "true") setSso(true);
        else passwordLogout();
      })
      .catch(() => passwordLogout());
  }, []);

  if (!sso) return <div></div>;
  return (
    <div className="text-center">
      <div className="form-signin">
        <h1 className="h3 mb-3 font-weight-normal">Sign out</h1>
        <p id="sso-logout-message">
          This signs you out of Dokimion. To sign out of AWS SSO too, choose <strong>Sign out</strong> at the top
          right of the AWS access portal page that opens next.
        </p>
        <form method="POST" action={getApiBaseUrl("user/sso-logout")}>
          <button type="submit" id="sso-logout-button" className="btn btn-lg btn-primary btn-block">
            Sign out of Dokimion
          </button>
        </form>
        <button type="button" className="btn btn-link" onClick={() => window.history.back()}>
          Cancel
        </button>
      </div>
    </div>
  );
}

export default Logout;
