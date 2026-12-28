from config.validation import is_placeholder


def test_translated_credential_placeholders_are_rejected():
    assert is_placeholder("Your Home Assistant API access token")
    assert is_placeholder("your_api_key")
    assert is_placeholder("Your Aliyun account access key secret")
    assert is_placeholder("ws://your-ip-or-domain:port/xiaozhi/v1/")


def test_real_credential_values_are_not_rejected():
    assert not is_placeholder("sk-live-abc123")
    assert not is_placeholder("https://assistant.example.com/websocket")
    assert not is_placeholder("a-real-secret-containing-the-word-your")
