import sys
import os
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
from fastapi.testclient import TestClient
from main import app

client = TestClient(app)

def test_auth_flow():
    import time
    ts = int(time.time())
    test_email = f"testuser_{ts}@example.com"
    test_user = f"user_{ts}"
    
    print("=== 1. Testing Registration ===")
    reg_payload = {
        "email": test_email,
        "username": test_user,
        "password": "Password123!",
        "verification_code": ""
    }
    reg_res = client.post("/api/v1/auth/register", json=reg_payload)
    print("Register Status:", reg_res.status_code)
    reg_json = reg_res.json()
    print("Register Response Data:", reg_json)
    assert reg_res.status_code == 200, f"Register failed: {reg_res.text}"
    assert "tokens" in reg_json.get("data", {}), "Missing tokens in register response"
    assert "expires_in" in reg_json["data"]["tokens"], "Missing expires_in in register response"
    token = reg_json["data"]["tokens"]["access_token"]

    print("\n=== 2. Testing Login ===")
    login_payload = {
        "account": test_email,
        "password": "Password123!"
    }
    login_res = client.post("/api/v1/auth/login", json=login_payload)
    print("Login Status:", login_res.status_code)
    login_json = login_res.json()
    print("Login Response Data:", login_json)
    assert login_res.status_code == 200, f"Login failed: {login_res.text}"
    assert "tokens" in login_json.get("data", {}), "Missing tokens in login response"
    assert "expires_in" in login_json["data"]["tokens"], "Missing expires_in in login response"

    print("\n=== 3. Testing Get Profile ===")
    headers = {"Authorization": f"Bearer {token}"}
    profile_res = client.get("/api/v1/user/profile", headers=headers)
    print("Profile Status:", profile_res.status_code)
    profile_json = profile_res.json()
    print("Profile Response Data:", profile_json)
    assert profile_res.status_code == 200, f"Profile failed: {profile_res.text}"
    assert profile_json["data"]["email"] == test_email

    print("\n=== 4. Testing Get Pro Status ===")
    pro_res = client.get("/api/v1/user/pro-status", headers=headers)
    print("Pro Status:", pro_res.status_code)
    print("Pro Response Data:", pro_res.json())
    assert pro_res.status_code == 200

    print("\n=== 5. Testing Send Verification Code ===")
    code_res = client.post("/api/v1/auth/send-code", json={"email": test_email})
    print("Send Code Status:", code_res.status_code)
    print("Send Code Response:", code_res.json())
    assert code_res.status_code == 200

    print("\n=== 6. Testing Forgot Password ===")
    forgot_res = client.post("/api/v1/auth/forgot-password", json={"email": test_email})
    print("Forgot Password Status:", forgot_res.status_code)
    print("Forgot Password Response:", forgot_res.json())
    assert forgot_res.status_code == 200

    # Retrieve code from DB to test reset-password
    from app.database import SessionLocal
    from app.models.user import User
    db = SessionLocal()
    user = db.query(User).filter(User.email == test_email).first()
    saved_code = user.verification_code
    db.close()
    print("Generated Verification Code in DB:", saved_code)
    assert saved_code is not None

    print("\n=== 7. Testing Reset Password with Code ===")
    reset_payload = {
        "email": test_email,
        "code": saved_code,
        "new_password": "NewPassword123!"
    }
    reset_res = client.post("/api/v1/auth/reset-password", json=reset_payload)
    print("Reset Password Status:", reset_res.status_code)
    print("Reset Password Response:", reset_res.json())
    assert reset_res.status_code == 200

    print("\n=== 8. Testing Login with New Password ===")
    login_new_res = client.post("/api/v1/auth/login", json={
        "account": test_email,
        "password": "NewPassword123!"
    })
    assert login_new_res.status_code == 200
    print("Login with new password OK!")

    print("\n[SUCCESS] ALL AUTH & VERIFICATION TESTS PASSED SUCCESSFULLY!")

if __name__ == "__main__":
    test_auth_flow()
