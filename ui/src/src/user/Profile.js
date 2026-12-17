import React, { useState, useEffect } from "react";
import { withRouter } from "../common/withRouter";
import { Link } from "react-router-dom";
import ControlledPopup from "../common/ControlledPopup";
import Backend from "../services/backend";
import "../App.css";

function Profile({ match }) {
  const profileId = match?.params?.profileId;
  const [profile, setProfile] = useState({});
  const [message, setMessage] = useState("");
  const [notFound, setNotFound] = useState(false);

  useEffect(() => {
    if (!profileId) return;
    setNotFound(false);
    Backend.get("user/" + profileId)
      .then(response => setProfile(response))
      .catch(error => {
        // 404 = no row in the users collection, e.g. the built-in admin account
        // (auth.admin.login), which exists only in quack.properties.
        if (String(error).includes("(404)")) {
          setNotFound(true);
        } else {
          setMessage("Couldn't get user: " + error);
        }
      });
  }, [profileId]);

  if (notFound) {
    return (
      <div>
        <h3>
          <span className="text-muted">User: {profileId}</span>
        </h3>
        <p>
          There is no user profile for this account. The built-in admin account has no profile; log in as a regular user
          to view or change a profile.
        </p>
      </div>
    );
  }

  return (
    <div>
      <ControlledPopup popupMessage={message} />
      <h3>
        <span className="text-muted">User: {profile.login}</span>
      </h3>
      <table className="tableUserProfile">
        <thead>
          <tr>
            <th className="headerUserProfile">Attribute</th>
            <th className="headerUserProfile">Value</th>
          </tr>
        </thead>
        <tbody>
          <tr>
            <td className="cellUserProfile">Login</td>
            <td className="cellUserProfile">{profile.login}</td>
          </tr>
          <tr>
            <td className="cellUserProfile">First Name</td>
            <td className="cellUserProfile">{profile.firstName}</td>
          </tr>
          <tr>
            <td className="cellUserProfile">Last Name</td>
            <td className="cellUserProfile">{profile.lastName}</td>
          </tr>
          <tr>
            <td className="cellUserProfile">Email</td>
            <td className="cellUserProfile">{profile.email}</td>
          </tr>
          <tr>
            <td className="cellUserProfile">Role</td>
            <td className="cellUserProfile">{profile.role}</td>
          </tr>
        </tbody>
      </table>
      <div className="row">
        <div className="col-12">
          <Link to={"/user/change-profile-redirect/" + profile.id}>Change Profile</Link>
        </div>
      </div>
    </div>
  );
}

export default withRouter(Profile);
