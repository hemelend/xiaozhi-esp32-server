# Control Panel: Volcengine Streaming TTS and Voice Cloning

This guide has four phases: preparation, configuration, voice cloning, and use. It covers configuring Volcengine dual-stream text-to-speech and voice cloning through the control panel.

## Phase 1: Preparation

The super administrator obtains access to the Volcengine Speech service and retrieves the App ID and Access Token. Volcengine provides a default voice resource that must be registered in this project.

To clone additional voices, purchase a multi-voice resource package. Copy each voice resource ID (`S_xxxxx`) into the project and assign the resource to the intended system accounts.

### 1. Enable the Volcengine Speech service

Visit https://console.volcengine.com/speech/app and create an application in application management. Enable the voice synthesis and voice cloning models.

### 2. Obtain the voice resource ID

Visit https://console.volcengine.com/speech/service/9999 and copy the App ID, Access Token, and voice resource ID (`S_xxxxx`).

![Fetch sound resources](images/image-clone-integration-01.png)

## Phase 2: Configure Volcengine

### 1. Enter the Volcengine configuration

Sign in with the super administrator account. Open **Model Configuration**, select **Speech Synthesis** in the left pane, find **Volcanic Dual-Stream Speech Synthesis**, and click **Edit**. Enter the Volcengine `App Id` in **Application ID**, enter `Access Token` in **Access Token**, and save.

### 2. Assign voice resources to system accounts

Sign in with the super administrator account and open **System Feature Configuration** in the control panel menu. Enable **Voice Cloning** and save. The **Voice Cloning** entry should then appear in the top menu.

Open **Voice Cloning** → **Voice Resources**, then click **Add**.

- Set **Platform Name** to **Volcanic Dual-Stream Speech Synthesis**.
- Enter the Volcengine voice resource ID (`S_xxxxx`) in **Voice Resource ID**.
- Select a system account in **Assigned Account**. You can assign the resource to your own account.
- Click **Save**.

## Phase 3: Clone the voice

If the message “Please contact the administrator to allocate the voice resources” appears after signing in and opening **Voice Cloning** → **Voice Cloning**, the resource ID has not been assigned to that account. Return to phase 2 and assign a resource.

After signing in, open **Voice Cloning** → **Voice Cloning**. If the page cannot be opened, continue with the remaining setup steps.

Select a voice resource from the list and click **Upload Audio**. Upload the sample, preview it if needed, and confirm the upload.

![Upload Audio](images/image-clone-integration-02.png)

After uploading the audio, the voice resource status changes to **Pending**. Click **Start Training** and wait 1–2 seconds for the result.

If training fails, hover over the **Error Message** icon to view the failure reason.

If training succeeds, the voice resource status changes to **Training Successful**. Click **Edit Voice Name** to rename the resource if desired and enable it for selection.

## Phase 4: Use the voice

Open **Agent Management**, select an agent, and click **Configure Roles**.

Set the text-to-speech provider to **Volcanic Dual-Stream Speech Synthesis**. In the voice list, select the resource whose name contains **Cloned Voice**, then save.

![Select Sound](images/image-clone-integration-03.png)

You can now wake the assistant and start talking.
