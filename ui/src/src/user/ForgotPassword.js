import React, { useState } from "react";
import { withRouter } from "../common/withRouter";
import Backend from "../services/backend";
import ControlledPopup from "../common/ControlledPopup";

function ForgotPassword() {
  const [login, setLogin] = useState("");
  const [message, setMessage] = useState("");

  function handleSubmit(event) {
    event.preventDefault();

    Backend.postPlain("user/forgot_password?login=" + encodeURIComponent(login))
      .then(response => {
        if (response && response.ok === false) {
          setMessage("Error: Unable to send a temporary password");
          return;
        }
        // The server answers the same whether or not the login exists.
        setMessage(
          "If that login has an email address, a temporary password has been sent to it. " +
            "It works once, within an hour; your current password still works."
        );
      })
      .catch(() => setMessage("Error: Unable to send a temporary password"));
  }

  return (
    <div className="text-center">
      <ControlledPopup popupMessage={message} />
      <form className="form-signin">
        <h1 className="h3 mb-3 font-weight-normal">Forgot Password</h1>
        <label htmlFor="login" className="sr-only">
          Login
        </label>
        <input
          type="text"
          id="login"
          name="login"
          className="form-control"
          placeholder="Login"
          required
          onChange={e => setLogin(e.target.value)}
        />
        <button className="btn btn-lg btn-primary btn-block" onClick={handleSubmit}>
          Send Email with Temporary Password
        </button>
      </form>
    </div>
  );
}

export default withRouter(ForgotPassword);
