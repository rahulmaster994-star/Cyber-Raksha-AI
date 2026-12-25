package com.cyberraksha.ai.engine

object SimSwapGuidance {
    val WARNING_SIGNS = listOf(
        "Sudden 'No Service' or 'Emergency Calls Only' for no network reason.",
        "Friends say calls/SMS go straight to voicemail or are unreachable.",
        "Unexpected SMS about SIM replacement or eSIM activation request.",
        "Bank OTPs stop arriving while login alerts appear in email."
    )

    val EMERGENCY_STEPS = listOf(
        "1. Immediately call your mobile operator (Jio 199, Airtel 121, Vi 199) from another phone and freeze the SIM.",
        "2. Call your bank's 24x7 fraud desk to freeze netbanking, UPI, and debit/credit cards.",
        "3. Call National Cyber Crime Helpline 1930 immediately if any unauthorized debit occurred.",
        "4. File a formal report at https://cybercrime.gov.in and note the acknowledgement number.",
        "5. Check sancharsaathi.gov.in (TAFCOP) to spot any unauthorized SIMs issued under your Aadhaar."
    )
}
