import React, { useEffect, useState } from "react";
import Backend from "../services/backend";

// Shown instead of the login form when the request came through the AWS load balancer's sign-in
// (it carries x-amzn-oidc-data) but Dokimion did not sign the user in: no account has their email,
// several do, or the sign-in could not be verified. The server composes the message; this page only
// shows it. Requests without that header (e.g. a port-forward for the admin) still get /login.
function SsoDenied() {
  const [message, setMessage] = useState("");

  useEffect(() => {
    Backend.get("user/sso-status")
      .then(status => {
        if (status.status === "signed-in") {
          window.location = "/"; // e.g. the account was created since: carry on
        } else if (status.status === "no-sso" || !status.message) {
          window.location = "/login"; // not an SSO request after all: the normal form
        } else {
          setMessage(status.message);
        }
      })
      .catch(() => setMessage("Dokimion could not check your AWS sign-in. Please try again later."));
  }, []);

  if (!message) return <div></div>;
  return (
    <div className="text-center">
      <div className="form-signin">
        <h1 className="h3 mb-3 font-weight-normal">No Dokimion access</h1>
        <p id="sso-denied-message">{message}</p>
      </div>
    </div>
  );
}

export default SsoDenied;
