package com.example.ui.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.LyvelSunsetCoral

data class CountryCode(
    val name: String,
    val iso: String,
    val dialCode: String,
    val flag: String
)

object CountryDirectory {
    val kenyaDefault = CountryCode("Kenya", "KE", "+254", "🇰🇪")

    val allCountries: List<CountryCode> = listOf(
        kenyaDefault,
        CountryCode("Uganda", "UG", "+256", "🇺🇬"),
        CountryCode("Tanzania", "TZ", "+255", "🇹🇿"),
        CountryCode("Rwanda", "RW", "+250", "🇷🇼"),
        CountryCode("Ethiopia", "ET", "+251", "🇪🇹"),
        CountryCode("Nigeria", "NG", "+234", "🇳🇬"),
        CountryCode("South Africa", "ZA", "+27", "🇿🇦"),
        CountryCode("Ghana", "GH", "+233", "🇬🇭"),
        CountryCode("United States", "US", "+1", "🇺🇸"),
        CountryCode("United Kingdom", "GB", "+44", "🇬🇧"),
        CountryCode("Afghanistan", "AF", "+93", "🇦🇫"),
        CountryCode("Albania", "AL", "+355", "🇦🇱"),
        CountryCode("Algeria", "DZ", "+213", "🇩🇿"),
        CountryCode("Andorra", "AD", "+376", "🇦🇩"),
        CountryCode("Angola", "AO", "+244", "🇦🇴"),
        CountryCode("Antigua and Barbuda", "AG", "+1", "🇦🇬"),
        CountryCode("Argentina", "AR", "+54", "🇦🇷"),
        CountryCode("Armenia", "AM", "+374", "🇦🇲"),
        CountryCode("Australia", "AU", "+61", "🇦🇺"),
        CountryCode("Austria", "AT", "+43", "🇦🇹"),
        CountryCode("Azerbaijan", "AZ", "+994", "🇦🇿"),
        CountryCode("Bahamas", "BS", "+1", "🇧🇸"),
        CountryCode("Bahrain", "BH", "+973", "🇧🇭"),
        CountryCode("Bangladesh", "BD", "+880", "🇧🇩"),
        CountryCode("Barbados", "BB", "+1", "🇧🇧"),
        CountryCode("Belarus", "BY", "+375", "🇧🇾"),
        CountryCode("Belgium", "BE", "+32", "🇧🇪"),
        CountryCode("Belize", "BZ", "+501", "🇧🇿"),
        CountryCode("Benin", "BJ", "+229", "🇧🇯"),
        CountryCode("Bhutan", "BT", "+975", "🇧🇹"),
        CountryCode("Bolivia", "BO", "+591", "🇧🇴"),
        CountryCode("Bosnia and Herzegovina", "BA", "+387", "🇧🇦"),
        CountryCode("Botswana", "BW", "+267", "🇧🇼"),
        CountryCode("Brazil", "BR", "+55", "🇧🇷"),
        CountryCode("Brunei", "BN", "+673", "🇧🇳"),
        CountryCode("Bulgaria", "BG", "+359", "🇧🇬"),
        CountryCode("Burkina Faso", "BF", "+226", "🇧🇫"),
        CountryCode("Burundi", "BI", "+257", "🇧🇮"),
        CountryCode("Cabo Verde", "CV", "+238", "🇨🇻"),
        CountryCode("Cambodia", "KH", "+855", "🇰🇭"),
        CountryCode("Cameroon", "CM", "+237", "🇨🇲"),
        CountryCode("Canada", "CA", "+1", "🇨🇦"),
        CountryCode("Central African Republic", "CF", "+236", "🇨🇫"),
        CountryCode("Chad", "TD", "+235", "🇹🇩"),
        CountryCode("Chile", "CL", "+56", "🇨🇱"),
        CountryCode("China", "CN", "+86", "🇨🇳"),
        CountryCode("Colombia", "CO", "+57", "🇨🇴"),
        CountryCode("Comoros", "KM", "+269", "🇰🇲"),
        CountryCode("Congo (DRC)", "CD", "+243", "🇨🇩"),
        CountryCode("Congo (Republic)", "CG", "+242", "🇨🇬"),
        CountryCode("Costa Rica", "CR", "+506", "🇨🇷"),
        CountryCode("Côte d'Ivoire", "CI", "+225", "🇨🇮"),
        CountryCode("Croatia", "HR", "+385", "🇭🇷"),
        CountryCode("Cuba", "CU", "+53", "🇨🇺"),
        CountryCode("Cyprus", "CY", "+357", "🇨🇾"),
        CountryCode("Czechia", "CZ", "+420", "🇨🇿"),
        CountryCode("Denmark", "DK", "+45", "🇩🇰"),
        CountryCode("Djibouti", "DJ", "+253", "🇩🇯"),
        CountryCode("Dominica", "DM", "+1", "🇩🇲"),
        CountryCode("Dominican Republic", "DO", "+1", "🇩🇴"),
        CountryCode("Ecuador", "EC", "+593", "🇪🇨"),
        CountryCode("Egypt", "EG", "+20", "🇪🇬"),
        CountryCode("El Salvador", "SV", "+503", "🇸🇻"),
        CountryCode("Equatorial Guinea", "GQ", "+240", "🇬🇶"),
        CountryCode("Eritrea", "ER", "+291", "🇪🇷"),
        CountryCode("Estonia", "EE", "+372", "🇪🇪"),
        CountryCode("Eswatini", "SZ", "+268", "🇸🇿"),
        CountryCode("Fiji", "FJ", "+679", "🇫🇯"),
        CountryCode("Finland", "FI", "+358", "🇫🇮"),
        CountryCode("France", "FR", "+33", "🇫🇷"),
        CountryCode("Gabon", "GA", "+241", "🇬🇦"),
        CountryCode("Gambia", "GM", "+220", "🇬🇲"),
        CountryCode("Georgia", "GE", "+995", "🇬🇪"),
        CountryCode("Germany", "DE", "+49", "🇩🇪"),
        CountryCode("Greece", "GR", "+30", "🇬🇷"),
        CountryCode("Grenada", "GD", "+1", "🇬🇩"),
        CountryCode("Guatemala", "GT", "+502", "🇬🇹"),
        CountryCode("Guinea", "GN", "+224", "🇬🇳"),
        CountryCode("Guinea-Bissau", "GW", "+245", "🇬🇼"),
        CountryCode("Guyana", "GY", "+592", "🇬🇾"),
        CountryCode("Haiti", "HT", "+509", "🇭🇹"),
        CountryCode("Honduras", "HN", "+504", "🇭🇳"),
        CountryCode("Hungary", "HU", "+36", "🇭🇺"),
        CountryCode("Iceland", "IS", "+354", "🇮🇸"),
        CountryCode("India", "IN", "+91", "🇮🇳"),
        CountryCode("Indonesia", "ID", "+62", "🇮🇩"),
        CountryCode("Iran", "IR", "+98", "🇮🇷"),
        CountryCode("Iraq", "IQ", "+964", "🇮🇶"),
        CountryCode("Ireland", "IE", "+353", "🇮🇪"),
        CountryCode("Israel", "IL", "+972", "🇮🇱"),
        CountryCode("Italy", "IT", "+39", "🇮🇹"),
        CountryCode("Jamaica", "JM", "+1", "🇯🇲"),
        CountryCode("Japan", "JP", "+81", "🇯🇵"),
        CountryCode("Jordan", "JO", "+962", "🇯🇴"),
        CountryCode("Kazakhstan", "KZ", "+7", "🇰🇿"),
        CountryCode("Kiribati", "KI", "+686", "🇰🇮"),
        CountryCode("Kuwait", "KW", "+965", "🇰🇼"),
        CountryCode("Kyrgyzstan", "KG", "+996", "🇰🇬"),
        CountryCode("Laos", "LA", "+856", "🇱🇦"),
        CountryCode("Latvia", "LV", "+371", "🇱🇻"),
        CountryCode("Lebanon", "LB", "+961", "🇱🇧"),
        CountryCode("Lesotho", "LS", "+266", "🇱🇸"),
        CountryCode("Liberia", "LR", "+231", "🇱🇷"),
        CountryCode("Libya", "LY", "+218", "🇱🇾"),
        CountryCode("Liechtenstein", "LI", "+423", "🇱🇮"),
        CountryCode("Lithuania", "LT", "+370", "🇱🇹"),
        CountryCode("Luxembourg", "LU", "+352", "🇱🇺"),
        CountryCode("Madagascar", "MG", "+261", "🇲🇬"),
        CountryCode("Malawi", "MW", "+265", "🇲🇼"),
        CountryCode("Malaysia", "MY", "+60", "🇲🇾"),
        CountryCode("Maldives", "MV", "+960", "🇲🇻"),
        CountryCode("Mali", "ML", "+223", "🇲🇱"),
        CountryCode("Malta", "MT", "+356", "🇲🇹"),
        CountryCode("Marshall Islands", "MH", "+692", "🇲🇭"),
        CountryCode("Mauritania", "MR", "+222", "🇲🇷"),
        CountryCode("Mauritius", "MU", "+230", "🇲🇺"),
        CountryCode("Mexico", "MX", "+52", "🇲🇽"),
        CountryCode("Micronesia", "FM", "+691", "🇫🇲"),
        CountryCode("Moldova", "MD", "+373", "🇲🇩"),
        CountryCode("Monaco", "MC", "+377", "🇲🇨"),
        CountryCode("Mongolia", "MN", "+976", "🇲🇳"),
        CountryCode("Montenegro", "ME", "+382", "🇲🇪"),
        CountryCode("Morocco", "MA", "+212", "🇲🇦"),
        CountryCode("Mozambique", "MZ", "+258", "🇲🇿"),
        CountryCode("Myanmar", "MM", "+95", "🇲🇲"),
        CountryCode("Namibia", "NA", "+264", "🇳🇦"),
        CountryCode("Nauru", "NR", "+674", "🇳🇷"),
        CountryCode("Nepal", "NP", "+977", "🇳🇵"),
        CountryCode("Netherlands", "NL", "+31", "🇳🇱"),
        CountryCode("New Zealand", "NZ", "+64", "🇳🇿"),
        CountryCode("Nicaragua", "NI", "+505", "🇳🇮"),
        CountryCode("Niger", "NE", "+227", "🇳🇪"),
        CountryCode("North Korea", "KP", "+850", "🇰🇵"),
        CountryCode("North Macedonia", "MK", "+389", "🇲🇰"),
        CountryCode("Norway", "NO", "+47", "🇳🇴"),
        CountryCode("Oman", "OM", "+968", "🇴🇲"),
        CountryCode("Pakistan", "PK", "+92", "🇵🇰"),
        CountryCode("Palau", "PW", "+680", "🇵🇼"),
        CountryCode("Palestine", "PS", "+970", "🇵🇸"),
        CountryCode("Panama", "PA", "+507", "🇵🇦"),
        CountryCode("Papua New Guinea", "PG", "+675", "🇵🇬"),
        CountryCode("Paraguay", "PY", "+595", "🇵🇾"),
        CountryCode("Peru", "PE", "+51", "🇵🇪"),
        CountryCode("Philippines", "PH", "+63", "🇵🇭"),
        CountryCode("Poland", "PL", "+48", "🇵🇱"),
        CountryCode("Portugal", "PT", "+351", "🇵🇹"),
        CountryCode("Qatar", "QA", "+974", "🇶🇦"),
        CountryCode("Romania", "RO", "+40", "🇷🇴"),
        CountryCode("Russia", "RU", "+7", "🇷🇺"),
        CountryCode("Saint Kitts and Nevis", "KN", "+1", "🇰🇳"),
        CountryCode("Saint Lucia", "LC", "+1", "🇱🇨"),
        CountryCode("Saint Vincent and the Grenadines", "VC", "+1", "🇻🇨"),
        CountryCode("Samoa", "WS", "+685", "🇼🇸"),
        CountryCode("San Marino", "SM", "+378", "🇸🇲"),
        CountryCode("São Tomé and Príncipe", "ST", "+239", "🇸🇹"),
        CountryCode("Saudi Arabia", "SA", "+966", "🇸🇦"),
        CountryCode("Senegal", "SN", "+221", "🇸🇳"),
        CountryCode("Serbia", "RS", "+381", "🇷🇸"),
        CountryCode("Seychelles", "SC", "+248", "🇸🇨"),
        CountryCode("Sierra Leone", "SL", "+232", "🇸🇱"),
        CountryCode("Singapore", "SG", "+65", "🇸🇬"),
        CountryCode("Slovakia", "SK", "+421", "🇸🇰"),
        CountryCode("Slovenia", "SI", "+386", "🇸🇮"),
        CountryCode("Solomon Islands", "SB", "+677", "🇸🇧"),
        CountryCode("Somalia", "SO", "+252", "🇸🇴"),
        CountryCode("South Korea", "KR", "+82", "🇰🇷"),
        CountryCode("South Sudan", "SS", "+211", "🇸🇸"),
        CountryCode("Spain", "ES", "+34", "🇪🇸"),
        CountryCode("Sri Lanka", "LK", "+94", "🇱🇰"),
        CountryCode("Sudan", "SD", "+249", "🇸🇩"),
        CountryCode("Suriname", "SR", "+597", "🇸🇷"),
        CountryCode("Sweden", "SE", "+46", "🇸🇪"),
        CountryCode("Switzerland", "CH", "+41", "🇨🇭"),
        CountryCode("Syria", "SY", "+963", "🇸🇾"),
        CountryCode("Taiwan", "TW", "+886", "🇹🇼"),
        CountryCode("Tajikistan", "TJ", "+992", "🇹🇯"),
        CountryCode("Thailand", "TH", "+66", "🇹🇭"),
        CountryCode("Timor-Leste", "TL", "+670", "🇹🇱"),
        CountryCode("Togo", "TG", "+228", "🇹🇬"),
        CountryCode("Tonga", "TO", "+676", "🇹🇴"),
        CountryCode("Trinidad and Tobago", "TT", "+1", "🇹🇹"),
        CountryCode("Tunisia", "TN", "+216", "🇹🇳"),
        CountryCode("Turkey", "TR", "+90", "🇹🇷"),
        CountryCode("Turkmenistan", "TM", "+993", "🇹🇲"),
        CountryCode("Tuvalu", "TV", "+688", "🇹🇻"),
        CountryCode("Ukraine", "UA", "+380", "🇺🇦"),
        CountryCode("United Arab Emirates", "AE", "+971", "🇦🇪"),
        CountryCode("Uruguay", "UY", "+598", "🇺🇾"),
        CountryCode("Uzbekistan", "UZ", "+998", "🇺🇿"),
        CountryCode("Vanuatu", "VU", "+678", "🇻🇺"),
        CountryCode("Vatican City", "VA", "+379", "🇻🇦"),
        CountryCode("Venezuela", "VE", "+58", "🇻🇪"),
        CountryCode("Vietnam", "VN", "+84", "🇻🇳"),
        CountryCode("Yemen", "YE", "+967", "🇾🇪"),
        CountryCode("Zambia", "ZM", "+260", "🇿🇲"),
        CountryCode("Zimbabwe", "ZW", "+263", "🇿🇼")
    ).distinctBy { it.iso }

    /**
     * Normalizes local phone input according to the selected dial code:
     * - Strips spaces, dashes, '+' signs
     * - Removes duplicate leading country code (e.g. "254712345678" -> "712345678")
     * - Removes leading "0" (e.g. "0712345678" -> "712345678")
     * Returns clean E.164 phone like "+254712345678", or empty string if no digits.
     */
    fun normalizePhoneNumber(dialCode: String, rawInput: String): String {
        val codeDigits = dialCode.filter { it.isDigit() }
        var digits = rawInput.filter { it.isDigit() }
        if (digits.isEmpty()) return ""

        // Strip repeated dial code prefix if user accidentally typed it (e.g. 254712... or +254712...)
        while (codeDigits.isNotEmpty() && digits.startsWith(codeDigits) && digits.length > codeDigits.length + 5) {
            digits = digits.removePrefix(codeDigits)
        }
        // Strip leading 0s (e.g. 0712345678 -> 712345678)
        digits = digits.trimStart('0')
        if (digits.isEmpty()) return ""
        return "+$codeDigits$digits"
    }

    /**
     * Sanitizes the raw text field input for the local number portion so typing 0 or 254
     * immediately cleans up in the UI box.
     */
    fun sanitizeLocalNumberInput(dialCode: String, rawInput: String): String {
        val codeDigits = dialCode.filter { it.isDigit() }
        var digits = rawInput.filter { it.isDigit() }
        if (codeDigits.isNotEmpty() && digits.startsWith(codeDigits) && digits.length > codeDigits.length) {
            digits = digits.removePrefix(codeDigits)
        }
        while (digits.startsWith("0")) {
            digits = digits.drop(1)
        }
        return digits.take(15)
    }
}

@Composable
fun CountryPickerDialog(
    selectedCountry: CountryCode,
    onSelectCountry: (CountryCode) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredCountries = remember(searchQuery) {
        if (searchQuery.isBlank()) {
            CountryDirectory.allCountries
        } else {
            val q = searchQuery.trim()
            CountryDirectory.allCountries.filter {
                it.name.contains(q, ignoreCase = true) ||
                    it.dialCode.contains(q, ignoreCase = true) ||
                    it.iso.contains(q, ignoreCase = true)
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF161822),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .testTag("country_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Which country are you from?",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search country or code (e.g. Kenya, +254)") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = LyvelSunsetCoral) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF1F2230),
                        unfocusedContainerColor = Color(0xFF1F2230),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = LyvelSunsetCoral,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("country_search_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredCountries, key = { it.iso }) { country ->
                        val isSelected = country.iso == selectedCountry.iso
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) LyvelSunsetCoral.copy(alpha = 0.2f) else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectCountry(country)
                                    onDismiss()
                                }
                                .testTag("country_item_${country.iso}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(text = country.flag, fontSize = 20.sp)
                                    Text(
                                        text = country.name,
                                        fontSize = 14.sp,
                                        color = Color.White,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                                Text(
                                    text = country.dialCode,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) LyvelSunsetCoral else Color.White.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
