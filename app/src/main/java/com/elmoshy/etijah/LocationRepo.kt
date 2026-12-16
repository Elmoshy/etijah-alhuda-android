package com.elmoshy.etijah

import android.content.Context
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

data class City(
    val name: String,
    val countryCode: String,
    val countryName: String,
    val lat: Double,
    val lng: Double,
    val tz: String,
    val method: String,
    val methodName: String,
) {
    /** الاسم العربي للمدينة إن وُجد في الخريطة، وإلا الاسم الأصلي كما هو في البيانات */
    val displayName: String get() = arabicCityName(name)
}

data class CountryEntry(
    val code: String,
    val name: String,
    val ar: String,
    val tz: String,
    val method: String,
    val methodName: String,
    val cities: List<CityLite>
)

data class CityLite(val name: String, val lat: Double, val lng: Double) {
    val displayName: String get() = arabicCityName(name)
}

/** تطبيع الاسم الأجنبي (إزالة التشكيل والحروف الخاصة) عشان يطابق مفاتيح خريطة الأسماء العربية */
fun normalizeCityEn(en: String): String {
    val repl = mapOf(
        'ā' to 'a', 'á' to 'a', 'à' to 'a', 'â' to 'a', 'ä' to 'a', 'ã' to 'a',
        'ē' to 'e', 'é' to 'e', 'è' to 'e', 'ê' to 'e', 'ë' to 'e',
        'ī' to 'i', 'í' to 'i', 'ì' to 'i', 'î' to 'i', 'ï' to 'i',
        'ō' to 'o', 'ó' to 'o', 'ò' to 'o', 'ô' to 'o', 'ö' to 'o', 'õ' to 'o',
        'ū' to 'u', 'ú' to 'u', 'ù' to 'u', 'û' to 'u', 'ü' to 'u',
        'ţ' to 't', 'ṭ' to 't', 'ş' to 's', 'ṣ' to 's', 'ģ' to 'g', 'ğ' to 'g',
        'ḩ' to 'h', 'ḥ' to 'h', 'ŵ' to 'w', 'ŷ' to 'y', 'ñ' to 'n', 'ç' to 'c', 'đ' to 'd',
        'ẓ' to 'z', 'ḍ' to 'd', 'ṯ' to 't', 'ṛ' to 'r', 'ḹ' to 'l', 'ḑ' to 'd'
    )
    val sb = StringBuilder()
    for (ch in en.lowercase()) {
        when {
            ch.code in 0x0300..0x036F -> Unit // علامات تشكيل مدمجة تحت/فوق الحرف (مثل z̧ في البيانات)
            repl.containsKey(ch) -> sb.append(repl[ch])
            ch == '\'' || ch == '’' || ch == '‘' || ch == 'ʼ' || ch == '`' || ch == '´' || ch == '.' -> Unit
            ch == '-' || ch == '_' -> sb.append(' ')
            else -> sb.append(ch)
        }
    }
    return sb.toString().replace(Regex("\\s+"), " ").trim()
}

fun arabicCityName(en: String): String = arabicCityNames[normalizeCityEn(en)] ?: en

/** أسماء عربية لمدن مصر والعواصم والمدن العربية الكبرى (المفاتيح بصورة مُطبَّعة من normalizeCityEn) */
private val arabicCityNames = mapOf(
    // مصر
    "cairo" to "القاهرة", "alexandria" to "الإسكندرية", "giza" to "الجيزة", "gizah" to "الجيزة",
    "shubra el kheima" to "شبرا الخيمة", "port said" to "بورسعيد", "suez" to "السويس", "attaqa" to "عتاقة",
    "ain sokhna" to "العين السخنة", "mansoura" to "المنصورة", "tanta" to "طنطا", "asyut" to "أسيوط",
    "ismailia" to "الإسماعيلية", "faiyum" to "الفيوم", "fayoum" to "الفيوم", "zagazig" to "الزقازيق",
    "aswan" to "أسوان", "damietta" to "دمياط", "minya" to "المنيا", "beni suef" to "بني سويف",
    "sohag" to "سوهاج", "hurghada" to "الغردقة", "qena" to "قنا", "luxor" to "الأقصر",
    "arish" to "العريش", "rafah" to "رفح", "mallawi" to "ملوي", "tima" to "طما", "akhmim" to "أخميم",
    "girga" to "جرجا", "tahta" to "طهطا", "qus" to "قوص", "nag hammadi" to "نجع حمادي",
    "esna" to "إسنا", "edfu" to "إدفو", "kom ombo" to "كوم أمبو", "shibin el kom" to "شبين الكوم",
    "banha" to "بنها", "tala" to "تلا", "kafr el sheikh" to "كفر الشيخ", "damanhur" to "دمنهور",
    "rosetta" to "رشيد", "rashid" to "رشيد", "edko" to "إدكو", "abu kabir" to "أبو كبير",
    "bilbais" to "بلبيس", "belbais" to "بلبيس", "minya el qamh" to "منيا القمح", "faqous" to "فاقوس",
    "hihya" to "ههيا", "desouk" to "دسوق", "baltim" to "بلطيم", "mersa matruh" to "مرسى مطروح",
    "sidi barrani" to "سيدي براني", "sallum" to "السلوم", "el alamein" to "العلمين", "siwa" to "واحة سيوة",
    "el kharga" to "الخارجة", "el dakhla" to "الداخلة", "farafra" to "الفرافرة", "halaib" to "حلايب",
    "shalatin" to "الشلاتين", "marsa alam" to "مرسى علم", "safaga" to "سفاجا", "el quseir" to "القصير",
    "dahab" to "دهب", "nuweiba" to "نويبع", "sharm el sheikh" to "شرم الشيخ", "taba" to "طابا",
    "ras sudr" to "رأس سدر", "el tor" to "الطور", "saint catherine" to "سانت كاترين", "nakhl" to "نخل",
    "bir al abd" to "بئر العبد", "el qantara" to "القنطرة", "fayed" to "فايد", "abu suwayr" to "أبو صوير",
    "el tel el kebir" to "التل الكبير", "helwan" to "حلوان", "el obour" to "العبور", "el shorouk" to "الشروق",
    "10th of ramadan" to "العاشر من رمضان", "10th of ramadan city" to "العاشر من رمضان",
    "sadat city" to "مدينة السادات", "beni mazar" to "بني مزار", "maghagha" to "مغاغة",
    "samalut" to "سمالوط", "deir mawass" to "دير مواس", "abu qurqas" to "أبو قرقاص", "el idwa" to "العدوة",
    "el fashn" to "الفشن", "samasta" to "سمسطا", "beba" to "ببا", "ausim" to "أوسيم", "awsim" to "أوسيم",
    "kerdasa" to "كرداسة", "atfih" to "أطفيح", "el badrashein" to "البدرشين", "el hawamidiya" to "الحوامدية",
    "el saf" to "الصف", "el wasit" to "الواسطة", "ibshway" to "إبشواي", "itsa" to "إطسا",
    "sinnuris" to "سنورس", "tamiyah" to "طامية", "yusuf el siddiq" to "يوسف الصديق",
    "zefta" to "زفتى", "el mahalla el kubra" to "المحلة الكبرى", "kafr el zayat" to "كفر الزيات",
    "samanoud" to "سمنود", "basyoun" to "بسيون", "qutur" to "قطور", "santa" to "سنطة",
    "meet ghamr" to "ميت غمر", "aga" to "أجا", "dekernes" to "دكرنس", "talkha" to "طلخا",
    "bilqas" to "بلقاس", "sherbin" to "شربين", "manzala" to "المنزلة", "el matareya" to "المطرية",
    "gamasa" to "جمصة", "nabroh" to "نبروه", "sinbillawin" to "السنبلاوين", "temayy el imdid" to "تمي الأمديد",
    "el kurdi" to "الكردي", "bani ubaid" to "بني عبيد", "qalyub" to "قليوب", "tukh" to "طوخ", "qaha" to "قها",
    "el khanka" to "الخانكة", "el qanater el kheiriya" to "القناطر الخيرية", "shibin el qanater" to "شبين القناطر",
    "menouf" to "منوف", "ashmoun" to "أشمون", "sers el layan" to "سرس الليان", "el bagour" to "الباجور",
    "quesna" to "قويسنا", "barket el saba" to "بركة السبع", "birket el saba" to "بركة السبع",
    "el shuhada" to "الشهداء", "kafr el dawwar" to "كفر الدوار", "abu hummus" to "أبو حمص",
    "kom hamada" to "كوم حمادة", "badr" to "بدر", "itay el barud" to "إيتاي البارود",
    "shubrakhit" to "شبراخيت", "el rahmaniya" to "الرحمانية", "el mahmoudiya" to "المحمودية",
    "wadi el natrun" to "وادي النطرون", "el nubariya" to "النوبارية", "hosh isa" to "حوش عيسى",
    "abu el matamir" to "أبو المطامير", "el delengat" to "الدلنجات", "sidi salem" to "سيدي سالم",
    "el hamoul" to "الحامول", "biyala" to "بيلا", "qallin" to "قلين", "fuwwa" to "فوه", "mutubas" to "مطوبس",
    "faraskur" to "فارسكور", "kafr saad" to "كفر سعد", "el zarqa" to "الزرقا", "ras el bar" to "رأس البر",
    "new damietta" to "دمياط الجديدة", "ezbet el borg" to "عزبة البرج", "el maragha" to "المراغة",
    "juhayna" to "جهينة", "el balyana" to "البلينا", "dar el salam" to "دار السلام", "armant" to "أرمنت",
    "naqada" to "نقادة", "qift" to "قفط", "deshna" to "دشنا", "abu tesht" to "أبو تشت", "farshout" to "فرشوط",
    "daraw" to "دراو", "el badari" to "البداري", "sidfa" to "سيدفا", "el ghanayem" to "الغنايم",
    "abu tig" to "أبو تيج", "el qusiya" to "القوصية", "deir rut" to "ديروط", "el fateh" to "الفتح",
    "manfalut" to "منفلوط", "abnub" to "أبنوب", "balat" to "بلاط", "baris" to "باريس",
    "ras gharib" to "رأس غارب", "berenice" to "برنيس", "abu zenima" to "أبو زنيمة", "abu redis" to "أبو رديس",
    "imbaba" to "إمبابة", "el dokki" to "الدقي", "el mohandessin" to "المهندسين", "agouza" to "العجوزة",
    "zamalek" to "الزمالك", "maadi" to "المعادي", "heliopolis" to "مصر الجديدة", "nasr city" to "مدينة نصر",
    "new cairo" to "القاهرة الجديدة", "october city" to "مدينة السادس من أكتوبر", "sheikh zayed" to "الشيخ زايد",
    "el haram" to "الهرم", "el warraq" to "الوراق", "saqqara" to "سقارة", "shubra" to "شبرا",
    "matai" to "مطاي", "awlad saqr" to "أولاد صقر", "kafr saqr" to "كفر صقر",
    "deyarb negm" to "ديرب نجم", "mashtoul el souk" to "مشتول السوق", "abu hammad" to "أبو حماد",
    "el qurein" to "القرين", "kanayat" to "القنايات", "hnasya" to "إهناسيا", "ehnasia" to "إهناسيا",
    "nasser" to "ناصر", "sadfa" to "سدفا",
    // السعودية
    "riyadh" to "الرياض", "jeddah" to "جدة", "mecca" to "مكة المكرمة", "makkah" to "مكة المكرمة",
    "medina" to "المدينة المنورة", "taif" to "الطائف", "dammam" to "الدمام", "khobar" to "الخبر",
    "dhahran" to "الظهران", "yanbu" to "ينبع", "jubail" to "الجبيل", "tabuk" to "تبوك",
    "khamis mushait" to "خميس مشيط", "abha" to "أبها", "jazan" to "جازان", "najran" to "نجران",
    "hail" to "حائل", "arar" to "عرعر", "sakaka" to "سكاكا", "buraydah" to "بريدة", "buraidah" to "بريدة",
    "unaizah" to "عنيزة", "wadi ad dawasir" to "وادي الدواسر", "afif" to "عفيف", "qatif" to "القطيف",
    "al hufuf" to "الهفوف", "hufuf" to "الهفوف", "kharj" to "الخرج", "majmaah" to "المجمعة",
    "zulfi" to "الزلفي", "dawadmi" to "الدوادمي", "shaqra" to "شقراء", "al ula" to "العلا",
    "az zabyah" to "الظبية", "umluj" to "أملج", "umm as sahik" to "أم الساهك", "turaif" to "طريف",
    "turayf" to "طريف", "turabah" to "تربة", "turubah" to "تربة", "tayma" to "تيماء", "tathlith" to "تثليث",
    "tarut" to "تاروت", "tanumah" to "تنومة", "tubarjal" to "طبرجل", "tabalah" to "تبالة",
    "sultanah" to "سلطانة", "ash shuqayri" to "الشقيري", "sayhat" to "سيهات", "samitah" to "صامطة",
    "sakakah" to "سكاكا", "safwa" to "صفوى", "sabya" to "صبيا", "rumah" to "رماح", "ras tanura" to "رأس تنورة",
    "rahimah" to "رحيمة", "rabigh" to "رابغ", "bishah" to "بيشة", "marat" to "مرات",
    "mahd adh dhahab" to "مهد الذهب", "layla" to "ليلى", "khulays" to "خليص", "khaybar" to "خيبر",
    "jizan" to "جازان", "haql" to "حقل", "hafar al batin" to "حفر الباطن", "fayfa" to "فيفا",
    "farasan" to "فرسان", "dukhnah" to "دخنة", "duba" to "ضباء", "damad" to "ضمد", "damad" to "ضمد", "abqaiq" to "بقيق",
    "baljurashi" to "بلجرشي", "badr hunayn" to "بدر حنين", "badr al janub" to "بدر الجنوب",
    "az zulfi" to "الزلفي", "at taraf" to "الطرف", "thuqbah" to "الثقبة",
    "as sulayyil" to "السليل", "sajir" to "ساجر", "as saffaniyah" to "السفانية", "ash shaqiq" to "الشقيق",
    "ar rayn" to "الرين", "ar rass" to "الرس", "an namas" to "النماص", "qurayyat" to "القريات",
    "al wajh" to "الوجه", "udhailiyah" to "العضيلية", "al qurayn" to "القرين", "qaisumah" to "القيصومة",
    "al qatif" to "القطيف", "al qarah" to "القارة", "al mutayrifi" to "المطيرفي", "al munayzilah" to "المنزلة",
    "al mindak" to "المندق", "al mithnab" to "المذنب", "madinah" to "المدينة المنورة", "al lith" to "الليث",
    "al khurmah" to "الخرمة", "al khafji" to "الخفجي", "al khabra" to "الخبراء", "al jumum" to "الجموم",
    "al jubaylah" to "الجبيلة", "al jubayl" to "الجبيل", "al hulwah" to "الحلوة", "al bukayriyah" to "البكيرية",
    "al battaliyah" to "البطالية", "al bahah" to "الباحة", "al awwamiyah" to "العوامية",
    "al artawiyah" to "الأرطاوية", "al aqeeq" to "العقيق", "al awjam" to "الأوجام",
    "adh dhibiyah" to "الذهبية", "ad diriyah" to "الدرعية", "ad dilam" to "الدلم", "ad darb" to "الدرب",
    "abu arish" to "أبو عريش", "suwayr" to "صوير", "tumayr" to "تمير", "al fuwayliq" to "الفويلق",
    "al majaridah" to "المجاردة", "yadamah" to "يدمة", "thuwal" to "ثول", "al muwayh" to "المويه",
    "al hada" to "الهدا", "ash shafa" to "الشفا", "sabt alalayah" to "سبت العلاية",
    "al mulayda" to "المليداء", "riyad al khabra" to "رياض الخبراء", "bariq" to "بارق", "al juaymah" to "الجعيمة",
    "sarat abidah" to "سراة عبيدة", "habuna" to "حبونا", "ranyah" to "رنية", "ash shamli" to "الشملي",
    "hawtah bani tamim" to "حوطة بني تميم", "dhahaban" to "ذهبان", "uqlat as suqur" to "عقلة الصقور",
    "king faisal military city" to "مدينة الملك فيصل العسكرية", "king khalid military city" to "مدينة الملك خالد العسكرية",
    "at tubi" to "الطوبي", "qibah" to "قبا", "mulayjah" to "مليجة", "misliyah" to "المصلية",
    "julayjilah" to "الجليجلة", "irqah" to "عرقة", "baqa" to "البقعة", "ayn ibn fuhayd" to "عين ابن فهيد",
    "an nimas" to "النماص", "inak" to "عينك", "al wadiah" to "الوديعة", "uyun al jiwa" to "عيون الجواء",
    "al uyaynah" to "العيينة", "al mubarraz" to "المبرز", "al markaz" to "المركز", "al majmaah" to "المجمعة",
    "al kharj" to "الخرج", "al jaradiyah" to "الجرادية", "al jafr" to "الجفر", "al hayathim" to "الهياثم",
    "al aqiq" to "العقيق", "ad daw\u0061dimi" to "الدوادمي", "al badai al wusta" to "البدائع الوسطى",
    "ain albaraha" to "عين البراحة", "mizhirah" to "مزهرة", "king abdullah city" to "مدينة الملك عبدالله",
    "al mashiliyah" to "المشعلية", "al juwain" to "الجوين", "khubash" to "خباش",
    // الإمارات وقطر والكويت وعُمان والبحرين
    "dubai" to "دبي", "abu dhabi" to "أبوظبي", "sharjah" to "الشارقة", "ajman" to "عجمان",
    "fujairah" to "الفجيرة", "ras al khaimah" to "رأس الخيمة", "umm al quwain" to "أم القيوين",
    "al ain" to "العين", "khor fakkan" to "خورفكان", "kalba" to "كلباء", "dibba" to "دبا",
    "doha" to "الدوحة", "al rayyan" to "الريان", "al wakrah" to "الوكرة", "lusail" to "لوسيل",
    "al khor" to "الخور", "dukhan" to "دخان", "mesaieed" to "مسيعيد",
    "kuwait city" to "مدينة الكويت", "al ahmadi" to "الأحمدي", "hawalli" to "حولي", "salmiya" to "السالمية",
    "jahra" to "الجهراء", "al jahra" to "الجهراء", "farwaniya" to "الفروانية", "mangaf" to "المنقف",
    "muscat" to "مسقط", "salalah" to "صلالة", "sohar" to "صحار", "nizwa" to "نزوى", "sur" to "صور",
    "ibri" to "عبري", "rustaq" to "الرستاق", "duqm" to "الدقم", "khasab" to "خصب",
    "manama" to "المنامة", "riffa" to "الرفاع", "al riffa" to "الرفاع", "muharraq" to "المحرق",
    "hamad town" to "مدينة حمد", "isa town" to "مدينة عيسى", "sitra" to "سترة",
    // الأردن وفلسطين ولبنان وسوريا والعراق واليمن
    "amman" to "عمّان", "irbid" to "إربد", "zarqa" to "الزرقاء", "aqaba" to "العقبة", "jerash" to "جرش",
    "karak" to "الكرك", "madaba" to "مادبا", "salt" to "السلط", "maan" to "معان", "ma an" to "معان",
    "ajloun" to "عجلون", "mafraq" to "المفرق",
    "jerusalem" to "القدس", "gaza" to "غزة", "ramallah" to "رام الله", "hebron" to "الخليل",
    "nablus" to "نابلس", "jenin" to "جنين", "tulkarm" to "طولكرم", "jericho" to "أريحا",
    "bethlehem" to "بيت لحم", "khan yunis" to "خان يونس",
    "beirut" to "بيروت", "tripoli" to "طرابلس", "sidon" to "صيدا", "tyre" to "صور", "zahle" to "زحلة",
    "jounieh" to "جونية", "baalbek" to "بعلبك", "byblos" to "جبيل",
    "damascus" to "دمشق", "aleppo" to "حلب", "homs" to "حمص", "latakia" to "اللاذقية", "tartus" to "طرطوس",
    "deir ez zor" to "دير الزور", "hama" to "حماة", "idlib" to "إدلب", "daraa" to "درعا",
    "qamishli" to "القامشلي", "raqqa" to "الرقة",
    "baghdad" to "بغداد", "basra" to "البصرة", "mosul" to "الموصل", "erbil" to "أربيل", "najaf" to "النجف",
    "karbala" to "كربلاء", "kirkuk" to "كركوك", "nasiriyah" to "الناصرية", "nasriya" to "الناصرية",
    "ramadi" to "الرمادي", "hillah" to "الحلة", "kut" to "الكوت", "amarah" to "العمارة",
    "diwaniyah" to "الديوانية", "baqubah" to "بعقوبة", "fallujah" to "الفلوجة",
    "sulaymaniyah" to "السليمانية", "duhok" to "دهوك", "samarra" to "سامراء",
    "sanaa" to "صنعاء", "aden" to "عدن", "taiz" to "تعز", "hodeidah" to "الحديدة", "mukalla" to "المكلا",
    "ibb" to "إب", "dhamar" to "ذمار", "marib" to "مأرب", "sayun" to "سيئون", "socotra" to "سقطرى",
    "zabid" to "زبيد", "lahij" to "لحج", "abyan" to "أبين",
    // السودان وليبيا وتونس والجزائر والمغرب وموريتانيا
    "khartoum" to "الخرطوم", "omdurman" to "أم درمان", "port sudan" to "بورتسودان", "kassala" to "كسلا",
    "nyala" to "نيالا", "el obeid" to "الأبيض", "wad madani" to "ود مدني", "atbara" to "عطبرة",
    "dongola" to "دنقلا", "kosti" to "كوستي", "juba" to "جوبا",
    "benghazi" to "بنغازي", "misrata" to "مصراتة", "bayda" to "البيضاء", "tobruk" to "طبرق",
    "sabha" to "سبها", "zawiya" to "الزاوية", "zuwara" to "زوارة", "zliten" to "زليتن",
    "sirte" to "سرت", "derna" to "درنة", "murzuq" to "مرزق", "ghat" to "غات",
    "tunis" to "تونس", "sfax" to "صفاقس", "sousse" to "سوسة", "kairouan" to "القيروان", "gabes" to "قابس",
    "bizerte" to "بنزرت", "gafsa" to "قفصة", "monastir" to "المنستير", "ariana" to "أريانة",
    "ben arous" to "بن عروس", "nabeul" to "نابل", "hammamet" to "الحمامات", "tozeur" to "توزر", "tataouine" to "تطاوين",
    "algiers" to "الجزائر العاصمة", "oran" to "وهران", "constantine" to "قسنطينة", "annaba" to "عنابة",
    "blida" to "البليدة", "tlemcen" to "تلمسان", "ouargla" to "ورقلة", "bejaia" to "بجاية",
    "tizi ouzou" to "تيزي وزو", "setif" to "سطيف", "djelfa" to "الجلفة", "ghardaia" to "غرداية",
    "adrar" to "أدرار", "tamanrasset" to "تمنراست", "el oued" to "الوادي", "biskra" to "بسكرة",
    "batna" to "باتنة", "mostaganem" to "مستغانم", "chlef" to "الشلف", "medea" to "المدية",
    "rabat" to "الرباط", "casablanca" to "الدار البيضاء", "marrakech" to "مراكش", "fes" to "فاس",
    "tangier" to "طنجة", "agadir" to "أكادير", "meknes" to "مكناس", "oujda" to "وجدة", "kenitra" to "القنيطرة",
    "tetouan" to "تطوان", "sale" to "سلا", "mohammedia" to "المحمدية", "el jadida" to "الجديدة",
    "beni mellal" to "بني ملال", "nador" to "الناظور", "taza" to "تازة", "laayoune" to "العيون",
    "essaouira" to "الصويرة", "chefchaouen" to "شفشاون",
    "nouakchott" to "نواكشوط", "nouadhibou" to "نواذيبو", "rosso" to "روسو", "kaedi" to "كيهيدي",
    "zouerat" to "زويرات", "atar" to "أطار",
)

object LocationRepo {
    @Volatile private var cache: List<CountryEntry>? = null

    fun load(ctx: Context): List<CountryEntry> {
        cache?.let { return it }
        synchronized(this) {
            cache?.let { return it }
            val list = runCatching {
                ctx.assets.open("locations.json.gz").use { input ->
                    GZIPInputStream(input).use { gz ->
                        BufferedReader(InputStreamReader(gz, Charsets.UTF_8)).use { it.readText() }
                    }
                }
            }.getOrElse {
                // fallback to min json
                ctx.assets.open("locations.min.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
            val arr = JSONArray(list)
            val out = ArrayList<CountryEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val code = o.optString("code")
                val name = o.optString("name")
                val ar = o.optString("ar", name)
                val tz = o.optString("tz", "UTC")
                val method = o.optString("method", "MUSLIM_WORLD_LEAGUE")
                val methodName = o.optString("methodName", "رابطة العالم الإسلامي")
                val ca = o.optJSONArray("cities") ?: JSONArray()
                val cities = ArrayList<CityLite>(ca.length())
                for (j in 0 until ca.length()) {
                    val a = ca.getJSONArray(j)
                    cities.add(CityLite(a.optString(0), a.optDouble(1), a.optDouble(2)))
                }
                out.add(CountryEntry(code, name, ar, tz, method, methodName, cities))
            }
            cache = out
            return out
        }
    }

    fun countries(ctx: Context): List<CountryEntry> = load(ctx)

    fun byCode(ctx: Context, code: String): CountryEntry? = load(ctx).firstOrNull { it.code == code }

    fun toCity(c: CountryEntry, cl: CityLite) = City(cl.name, c.code, c.ar.ifBlank { c.name }, cl.lat, cl.lng, c.tz, c.method, c.methodName)

    fun defaultCity(ctx: Context): City {
        val countries = load(ctx)
        val eg = countries.firstOrNull { it.code == "EG" } ?: countries.first()
        val tanta = eg.cities.firstOrNull { it.name.equals("Tanta", true) || it.name.contains("Tanta") }
            ?: eg.cities.first()
        return toCity(eg, tanta)
    }

    fun findCity(ctx: Context, countryCode: String, cityName: String): City? {
        val c = byCode(ctx, countryCode) ?: return null
        val cl = c.cities.firstOrNull { it.name == cityName } ?: c.cities.firstOrNull { it.name.equals(cityName, true) } ?: return null
        return toCity(c, cl)
    }

    fun nearest(ctx: Context, lat: Double, lng: Double): City {
        var best: City? = null
        var bestD = Double.MAX_VALUE
        for (c in load(ctx)) {
            for (cl in c.cities) {
                val d = haversine(lat, lng, cl.lat, cl.lng)
                if (d < bestD) { bestD = d; best = toCity(c, cl) }
            }
        }
        return best ?: defaultCity(ctx)
    }

    private fun haversine(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val R = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
            Math.sin(dLon / 2) * Math.sin(dLon / 2)
        return 2 * R * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
    }
}
