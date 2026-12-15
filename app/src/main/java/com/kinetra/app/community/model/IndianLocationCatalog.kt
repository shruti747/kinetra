package com.kinetra.app.community.model

/**
 * Complete catalog of all 28 Indian States and 8 Union Territories with major cities.
 * Used for dependent State -> City dropdown selection and client-side validation.
 */
object IndianLocationCatalog {

    val stateToCities: Map<String, List<String>> = linkedMapOf(
        "Andhra Pradesh" to listOf("Visakhapatnam", "Vijayawada", "Guntur", "Nellore", "Kurnool", "Kakinada", "Rajahmundry", "Tirupati", "Kadapa", "Anantapur", "Eluru", "Ongole", "Vizianagaram", "Machilipatnam", "Tenali", "Chittoor", "Srikakulam"),
        "Arunachal Pradesh" to listOf("Itanagar", "Naharlagun", "Pasighat", "Tawang", "Ziro", "Bomdila", "Along", "Tezu", "Roing", "Namsai"),
        "Assam" to listOf("Guwahati", "Silchar", "Dibrugarh", "Jorhat", "Nagaon", "Tinsukia", "Tezpur", "Bongaigaon", "Karimganj", "Sivasagar", "Goalpara", "Barpeta"),
        "Bihar" to listOf("Patna", "Gaya", "Bhagalpur", "Muzaffarpur", "Purnia", "Darbhanga", "Bihar Sharif", "Arrah", "Begusarai", "Katihar", "Munger", "Chhapra", "Saharsa", "Sasaram", "Hajipur"),
        "Chhattisgarh" to listOf("Raipur", "Bhilai", "Bilaspur", "Korba", "Durg", "Rajnandgaon", "Jagdalpur", "Raigarh", "Ambikapur", "Dhamtari", "Mahasamund"),
        "Goa" to listOf("Panaji", "Margao", "Vasco da Gama", "Mapusa", "Ponda", "Bicholim", "Curchorem", "Canacona"),
        "Gujarat" to listOf("Ahmedabad", "Surat", "Vadodara", "Rajkot", "Bhavnagar", "Jamnagar", "Junagadh", "Gandhinagar", "Anand", "Nadiad", "Morbi", "Mehsana", "Bharuch", "Vapi", "Navsari", "Porbandar", "Bhuj"),
        "Haryana" to listOf("Gurugram", "Faridabad", "Panipat", "Ambala", "Yamunanagar", "Rohtak", "Hisar", "Karnal", "Sonipat", "Panchkula", "Bhiwani", "Sirsa", "Bahadurgarh", "Rewari"),
        "Himachal Pradesh" to listOf("Shimla", "Dharamshala", "Solan", "Mandi", "Palampur", "Baddi", "Nahan", "Kullu", "Manali", "Hamirpur", "Una", "Chamba", "Bilaspur"),
        "Jharkhand" to listOf("Ranchi", "Jamshedpur", "Dhanbad", "Bokaro Steel City", "Deoghar", "Hazaribagh", "Giridih", "Ramgarh", "Phusro", "Medininagar", "Chaibasa"),
        "Karnataka" to listOf("Bengaluru", "Mysuru", "Hubballi", "Dharwad", "Mangaluru", "Belagavi", "Kalaburagi", "Davanagere", "Ballari", "Vijayapura", "Shivamogga", "Tumakuru", "Udupi", "Hassan", "Mandya", "Chikkamagaluru", "Bidar"),
        "Kerala" to listOf("Thiruvananthapuram", "Kochi", "Kozhikode", "Kollam", "Thrissur", "Kannur", "Alappuzha", "Kottayam", "Palakkad", "Malappuram", "Manjeri", "Thalassery", "Kasaragod", "Pathanamthitta", "Idukki"),
        "Madhya Pradesh" to listOf("Indore", "Bhopal", "Jabalpur", "Gwalior", "Ujjain", "Sagar", "Dewas", "Satna", "Ratlam", "Rewa", "Murwara", "Singrauli", "Burhanpur", "Khandwa", "Chhindwara", "Vidisha"),
        "Maharashtra" to listOf("Mumbai", "Pune", "Nagpur", "Thane", "Nashik", "Kalyan-Dombivli", "Vasai-Virar", "Chhatrapati Sambhajinagar", "Navi Mumbai", "Solapur", "Kolhapur", "Amravati", "Nanded", "Sangli", "Jalgaon", "Akola", "Latur", "Ahilyanagar", "Satara"),
        "Manipur" to listOf("Imphal", "Thoubal", "Bishnupur", "Churachandpur", "Kakching", "Ukhrul", "Senapati"),
        "Meghalaya" to listOf("Shillong", "Tura", "Jowai", "Nongpoh", "Nongstoin", "Williamnagar", "Baghmara"),
        "Mizoram" to listOf("Aizawl", "Lunglei", "Champhai", "Serchhip", "Kolasib", "Saiha", "Lawngtlai"),
        "Nagaland" to listOf("Kohima", "Dimapur", "Mokokchung", "Tuensang", "Wokha", "Zunheboto", "Mon"),
        "Odisha" to listOf("Bhubaneswar", "Cuttack", "Rourkela", "Brahmapur", "Sambalpur", "Puri", "Balasore", "Bhadrak", "Baripada", "Jharsuguda", "Jeypore", "Angul"),
        "Punjab" to listOf("Ludhiana", "Amritsar", "Jalandhar", "Patiala", "Bathinda", "Mohali", "Hoshiarpur", "Pathankot", "Moga", "Batala", "Abohar", "Phagwara", "Firozpur"),
        "Rajasthan" to listOf("Jaipur", "Jodhpur", "Kota", "Bikaner", "Ajmer", "Udaipur", "Bhilwara", "Alwar", "Bharatpur", "Sikar", "Pali", "Sri Ganganagar", "Tonk", "Kishangarh", "Beawar", "Jaisalmer"),
        "Sikkim" to listOf("Gangtok", "Namchi", "Gyalshing", "Mangan", "Rangpo", "Singtam"),
        "Tamil Nadu" to listOf("Chennai", "Coimbatore", "Madurai", "Tiruchirappalli", "Salem", "Tirunelveli", "Erode", "Vellore", "Thoothukudi", "Tiruppur", "Thanjavur", "Dindigul", "Ranipet", "Sivakasi", "Karur", "Hosur", "Nagercoil", "Kanchipuram", "Kumbakonam", "Cuddalore", "Tiruvannamalai", "Ooty", "Pollachi", "Nagapattinam", "Namakkal"),
        "Telangana" to listOf("Hyderabad", "Warangal", "Nizamabad", "Khammam", "Karimnagar", "Ramagundam", "Mahabubnagar", "Nalgonda", "Adilabad", "Suryapet", "Siddipet", "Miryalaguda"),
        "Tripura" to listOf("Agartala", "Udaipur", "Dharmanagar", "Kailashahar", "Belonia", "Ambassa"),
        "Uttar Pradesh" to listOf("Lucknow", "Kanpur", "Ghaziabad", "Agra", "Meerut", "Varanasi", "Prayagraj", "Bareilly", "Aligarh", "Moradabad", "Saharanpur", "Gorakhpur", "Noida", "Greater Noida", "Firozabad", "Jhansi", "Muzaffarnagar", "Mathura", "Ayodhya"),
        "Uttarakhand" to listOf("Dehradun", "Haridwar", "Roorkee", "Haldwani", "Rudrapur", "Kashipur", "Rishikesh", "Nainital", "Almora", "Pithoragarh"),
        "West Bengal" to listOf("Kolkata", "Howrah", "Asansol", "Siliguri", "Durgapur", "Bardhaman", "Malda", "Baharampur", "Habra", "Kharagpur", "Shantipur", "Dankuni", "Haldia", "Darjeeling", "Jalpaiguri"),
        // Union Territories
        "Andaman and Nicobar Islands" to listOf("Port Blair", "Diglipur", "Mayabunder", "Rangat", "Car Nicobar"),
        "Chandigarh" to listOf("Chandigarh"),
        "Dadra and Nagar Haveli and Daman and Diu" to listOf("Daman", "Diu", "Silvassa"),
        "Delhi" to listOf("New Delhi", "North Delhi", "South Delhi", "East Delhi", "West Delhi", "Central Delhi", "Dwarka", "Rohini"),
        "Jammu and Kashmir" to listOf("Srinagar", "Jammu", "Anantnag", "Baramulla", "Udhampur", "Kathua", "Sopore", "Pulwama"),
        "Ladakh" to listOf("Leh", "Kargil"),
        "Lakshadweep" to listOf("Kavaratti", "Agatti", "Amini", "Minicoy"),
        "Puducherry" to listOf("Puducherry", "Karaikal", "Mahe", "Yanam")
    )

    val allStates: List<String> = stateToCities.keys.toList()

    fun isValidState(state: String?): Boolean =
        !state.isNullOrBlank() && stateToCities.keys.any { it.equals(state.trim(), ignoreCase = true) }

    fun citiesForState(state: String?): List<String> {
        if (state.isNullOrBlank()) return emptyList()
        val key = stateToCities.keys.firstOrNull { it.equals(state.trim(), ignoreCase = true) } ?: return emptyList()
        return stateToCities[key].orEmpty()
    }

    fun isValidCityForState(state: String?, city: String?): Boolean {
        if (state.isNullOrBlank() || city.isNullOrBlank()) return false
        return citiesForState(state).any { it.equals(city.trim(), ignoreCase = true) }
    }

    fun searchStates(query: String): List<String> {
        val q = query.trim()
        if (q.isEmpty()) return allStates
        return allStates.filter { it.contains(q, ignoreCase = true) }
    }

    fun searchCities(state: String?, query: String): List<String> {
        val cities = citiesForState(state)
        val q = query.trim()
        if (q.isEmpty()) return cities
        return cities.filter { it.contains(q, ignoreCase = true) }
    }

    fun formatLocation(city: String, state: String): String = "${city.trim()}, ${state.trim()}"
}
