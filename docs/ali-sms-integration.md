# Alibaba Cloud SMS Integration

Sign in to the [Alibaba Cloud console](https://dysms.console.aliyun.com/overview) and open **SMS Service**.

## Step 1: Add a signature

![SMS signature setup](images/alisms/sms-01.png)
![SMS signature setup](images/alisms/sms-02.png)

After creating the signature, set the `aliyun.sms.sign_name` parameter in the admin console to its name.

## Step 2: Add a template

![SMS template setup](images/alisms/sms-11.png)

After creating the template, set the `aliyun.sms.sms_code_template_code` parameter in the admin console to its template code.

The signature may take up to seven business days to be approved by the carrier. SMS messages cannot be sent until approval is complete. You can continue with the next steps while you wait.

## Step 3: Create an SMS account and grant permissions

Sign in to the [Alibaba Cloud console](https://ram.console.aliyun.com/overview?activeTab=overview) and open **Resource Access Management (RAM)**.

![RAM account setup](images/alisms/sms-21.png)
![RAM account setup](images/alisms/sms-22.png)
![RAM account setup](images/alisms/sms-23.png)
![RAM account setup](images/alisms/sms-24.png)
![RAM account setup](images/alisms/sms-25.png)

After completing the setup, add the credentials to the admin console:

- `aliyun.sms.access_key_id`
- `aliyun.sms.access_key_secret`

## Step 4: Enable mobile registration

1. Once the settings above are complete, the page should look like this. If it does not, check whether any step was missed.

   ![Mobile registration settings](images/alisms/sms-31.png)

2. Set `server.allow_user_register` to `true` to allow non-admin users to register.
3. Set `server.enable_mobile_register` to `true` to enable mobile registration.

   ![Mobile registration settings](images/alisms/sms-32.png)
