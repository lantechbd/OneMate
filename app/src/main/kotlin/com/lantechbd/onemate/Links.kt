package com.lantechbd.onemate

/**
 * Public pages required by Google Play. Upload the files from the "web" folder of this project to
 * this address, or change BASE here (and in the Play Console) to wherever they are hosted.
 */
object Links {
    private const val BASE = "https://lantechbd.com/onemate"
    const val PRIVACY = "$BASE/privacy-policy.html"
    const val TERMS = "$BASE/terms.html"
    const val DELETE_ACCOUNT = "$BASE/delete-account.html"
    const val SUPPORT_EMAIL = "lantechbd.apps@gmail.com"

    /**
     * Address of the feedback receiver (the Google Apps Script web app from the "feedback-backend" folder).
     * Paste the "Web app URL" between the quotes after deploying it. While it is empty, feedback opens the phone's mail app instead.
     */
    const val FEEDBACK_URL = ""

    /**
     * Address of the AI explanation service (the Cloud Function from the "ai-backend" folder).
     * Paste its URL between the quotes after deploying it. While it is empty, the AI button says the service is not switched on yet.
     */
    const val AI_URL = ""

    /** Must be the same text as SHARED_KEY in feedback-backend/Code.gs. It only keeps random web traffic away. */
    const val FEEDBACK_KEY = "c168b4a20088db0b2338fed0"
}
