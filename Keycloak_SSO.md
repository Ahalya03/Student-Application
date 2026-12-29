# SSO with Keycloak – Setup and Testing Guide

This guide documents the local Single Sign-On (SSO) setup for the **Library** and **Student** Spring Boot applications using **Keycloak**.

## 1. Application details

| Component | URL | Port |
|---|---|---:|
| Keycloak | http://localhost:8180 | 8180 |
| Library application | http://localhost:8080 | 8080 |
| Student application | http://localhost:8082 | 8082 |
| Keycloak Admin Console | http://localhost:8180/admin | 8180 |

**Keycloak realm:** `library-realm`

**Keycloak clients:**
- `library-client` – Library application
- `student-client` – Student application

**OAuth2 registration ID in both applications:** `keycloak`

**Issuer URI:**
```text
http://localhost:8180/realms/library-realm
```

## 2. Start Keycloak

Open Command Prompt and run:

```cmd
cd C:\keycloak-26.8.4\bin
kc.bat start-dev --http-port=8180
```

Wait until Keycloak reports that the server has started.

Open the Admin Console:

```text
http://localhost:8180/admin
```

Sign in using the Keycloak administrator account created during setup.

## 3. Keycloak realm and client configuration

### 3.1 Create or select the realm

1. Open the Keycloak Admin Console.
2. Select or create the realm named `library-realm`.
3. Perform the client and user configuration inside this realm.

### 3.2 Configure `library-client`

Create an OpenID Connect client with these settings:

| Setting | Value |
|---|---|
| Client ID | `library-client` |
| Client authentication | ON |
| Standard flow | ON |
| Valid redirect URI | `http://localhost:8080/login/oauth2/code/keycloak` |
| Valid post logout redirect URI | `http://localhost:8080/auth/logout-success` |
| Backchannel logout URL | `http://localhost:8080/logout/connect/back-channel/keycloak` |
| Backchannel logout session required | ON |

Copy the client secret from the Credentials tab. Configure it as the `KEYCLOAK_CLIENT_SECRET` environment variable for the Library application.

### 3.3 Configure `student-client`

Create another OpenID Connect client:

| Setting | Value |
|---|---|
| Client ID | `student-client` |
| Client authentication | ON |
| Standard flow | ON |
| Valid redirect URI | `http://localhost:8082/login/oauth2/code/keycloak` |
| Valid post logout redirect URI | `http://localhost:8082/logout-success` |
| Backchannel logout URL | `http://localhost:8082/logout/connect/back-channel/keycloak` |
| Backchannel logout session required | ON |

Copy the client secret from the Credentials tab. Configure it as the `STUDENT_CLIENT_SECRET` environment variable for the Student application.

> Keep client secrets private. Do not commit them to Git or share them in screenshots or messages.

## 4. Create a Keycloak test user

1. In the `library-realm`, open **Users**.
2. Select **Add user**.
3. Enter a username and an email address.
4. Save the user.
5. Open the **Credentials** tab and set a password.
6. Turn **Temporary** OFF if the test should not require a password change at first login.
7. Save the credentials.

For a Library user to be mapped to the application account, the Keycloak user's email must match the email stored in the Library MySQL database.

The current setup has separate account creation:
- `POST /users/register` creates a Library account in MySQL.
- A matching Keycloak user must also exist in the realm.
- The same email address is used to map the Keycloak login to the Library account.

Creating a Keycloak user alone does not automatically create a Library database user.



Set the Student client secret before starting the application:

```cmd
set STUDENT_CLIENT_SECRET=your-student-client-secret
```

## 7. Important SSO endpoints

### 7.1 Library application

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `http://localhost:8080/oauth2/authorization/keycloak` | Start Library SSO login |
| GET | `http://localhost:8080/login/oauth2/code/keycloak` | OAuth2 callback; normally called by the browser after Keycloak login |
| GET | `http://localhost:8080/users/U001` | Example protected Library user endpoint |
| POST | `http://localhost:8080/auth/local-logout` | Log out from the Library application only |
| POST | `http://localhost:8080/auth/session-logout` | Initiate global OIDC/Keycloak logout |
| GET | `http://localhost:8080/auth/logout-success` | Library logout success page |
| POST | `http://localhost:8080/users/register` | Register a Library user in MySQL |

The user ID `U001` is only an example. Use the ID of the account being tested.

### 7.2 Student application

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `http://localhost:8082/oauth2/authorization/keycloak` | Start Student SSO login |
| GET | `http://localhost:8082/login/oauth2/code/keycloak` | OAuth2 callback; normally called by the browser after Keycloak login |
| GET | `http://localhost:8082/students` | Example protected Student endpoint |
| GET | `http://localhost:8082/session-status` | Check whether the Student app session is authenticated |
| POST | `http://localhost:8082/logout/local` | Log out from Student application only |
| POST | `http://localhost:8082/logout` | Initiate Student OIDC/global logout, as configured |
| GET | `http://localhost:8082/logout-success` | Student logout success page |

### 7.3 Keycloak endpoints

| Endpoint | Purpose |
|---|---|
| `http://localhost:8180/admin` | Keycloak Admin Console |
| `http://localhost:8180/realms/library-realm/account` | Keycloak account page; useful for checking whether the central Keycloak session is active |


The callback and back-channel endpoints are handled by Spring Security. Do not normally call the OAuth2 callback manually.

## 8. SSO login procedure

Use a normal browser window for the clearest end-to-end SSO test.

1. Start Keycloak.
2. Start the Library application.
3. Start the Student application.
4. Open the Library SSO URL:

   ```text
   http://localhost:8080/oauth2/authorization/keycloak
   ```

5. Keycloak login page appears if there is no active Keycloak browser session.
6. Sign in using the test user's Keycloak credentials.
7. Keycloak redirects the browser to the Library callback.
8. The Library application creates its local authenticated session.
9. Open the Student application:

   ```text
   http://localhost:8082/students
   ```

10. The Student application redirects through Keycloak. Since the browser already has a Keycloak SSO session, the user should normally be authenticated without entering credentials again.
11. Check the Student session:

   ```text
   http://localhost:8082/session-status
   ```

Expected response:

```text
You are logged in to Student application
```

**Important:** SSO means the user authenticates once with Keycloak. Each application still has its own local application session and its own session cookie.

## 9. Local logout procedure

Local logout ends the session in one application only. It does not end the central Keycloak SSO session or automatically log the user out of the other application.

### 9.1 Library local logout

Send:

```http
POST http://localhost:8080/auth/local-logout
```

Expected response:

```text
Library application local logout successful
```

Then request a protected Library endpoint, for example:

```http
GET http://localhost:8080/users/U001
```

Expected result: unauthenticated response, normally HTTP `401` for an API request.

Now check the Student application:

```http
GET http://localhost:8082/session-status
```

If its own session was not logged out or expired, it should still report that the user is logged in.

### 9.2 Student local logout

Send:

```http
POST http://localhost:8082/logout/local
```

Expected response:

```text
Student application local logout successful
```

Then request:

```http
GET http://localhost:8082/session-status
```

Expected result: logged-out status.

The Library session should remain active if it was not separately logged out.

### 9.3 What happens after local logout?

If the user opens the application SSO URL again, Keycloak may authenticate the user automatically because the central Keycloak session is still active. This is expected behaviour and does not mean local logout failed.

## 10. Global logout procedure

Global logout is intended to end the central Keycloak SSO session and notify participating applications through OIDC back-channel logout.

### 10.1 Initiate global logout from Library

Send:

```http
POST http://localhost:8080/auth/session-logout
```

The response may be a redirect to Keycloak. In Postman, inspect the `Location` response header if Postman does not complete the browser redirect.

For a browser-based test, complete the redirect in the same browser context that performed the login. Do not share or publish a redirect URL containing an `id_token_hint` or other token.

After the Keycloak logout flow completes, the browser should return to:

```text
http://localhost:8080/auth/logout-success
```

### 10.2 Verify global logout

Check the Library protected endpoint:

```http
GET http://localhost:8080/users/U001
```

Expected result: HTTP `401 Unauthorized`.

Check the Student application:

```http
GET http://localhost:8082/session-status
```

Expected result: logged-out status, provided the Student session was created in the same relevant OIDC login context and its back-channel logout notification was processed.

Also open:

```text
http://localhost:8180/realms/library-realm/account
```

If the central Keycloak session has ended, Keycloak should ask the user to sign in again.


## 12. New user registration and SSO mapping

The Library registration endpoint creates the local Library user:

```http
POST http://localhost:8080/users/register
Content-Type: application/json
```

Example request body:

```json
{
  "username": "student",
  "email": "student@gmail.com",
  "password": "Student@123"
}
```

Expected response is a successful registration response containing the new user's details and generated user ID.

Then create a Keycloak user in `library-realm` with the same email address:

```text
student@gmail.com
```

Set the Keycloak password and ensure the account is enabled.

Now start Library SSO and sign in using that Keycloak account. The Library application should find the matching MySQL user by email and map the authenticated identity to the local Library user.

**Current design note:** Library registration and Keycloak user creation are separate operations. There is no automatic user synchronization unless additional integration is implemented.

## 13. Postman testing guidance

For API tests:

1. Use the same Postman environment and cookie jar consistently.
2. Complete the browser-based OAuth2 login flow where required, or use the app's supported OAuth2 setup.
3. Keep the session cookie for each application separate:
   - `LIBRARYSESSION` for Library.
   - `STUDENTSESSION` for Student.
4. Do not manually copy one application's session cookie into the other application.
5. For a test involving two simultaneous sessions, use two independent browser profiles or separate Postman cookie jars.
6. When testing logout, make sure the request uses the cookie belonging to the session you intend to log out.
7. For API endpoints, unauthenticated requests are expected to return JSON `401` rather than an HTML login page, according to the configured API security behaviour.



---

**End of guide**
