package com.kafecatisma.app

import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Yerde yatanın boyu. */
const val LOW_H = 0.55f

/** Oyuncu ya da bot: konum, can, silahlar. */
class Fighter {
    var x = 0f
    var y = 0f
    var z = 0f
    var yaw = 0f
    var pitch = 0f
    var vx = 0f
    var vz = 0f
    var vy = 0f
    var onGround = true
    var hp = 100f
    var crouch = 0f
    var crouchWanted = false
    /** Yüzükoyun yatma: 0 ayakta/çömelik, 1 yerde. */
    var prone = 0f
    var proneWanted = false
    /** Yatarken bedenin zemin eğimine uyması (çizici). */
    var lieTilt = 0f
    /** Yumruk: vuruşun kalan süresi, hangi el; gardda kalma süresi ve ellerin garda kalkması (0..1). */
    var punchT = 0f
    var punchR = false
    var guardT = 0f
    var guardK = 0f
    var money = 800
    var kills = 0
    var deaths = 0
    var name = ""
    /** Telsizdeki sesinin perdesi: herkesinki biraz farklı. */
    var voice = 1f
    var hurtSayT = 0f
    var helpSaid = false
    // İsim etiketinin ekrandaki yeri (çizici hesaplar)
    @Volatile var tagX = 0f
    @Volatile var tagY = 0f
    @Volatile var tagOn = false
    var primary: Weapon? = null
    var slot = 0
    /** Satın alınan yedek silah (TK-9); yoksa bedava tabanca. */
    var sidearm: Weapon? = null
    /** Hayatta kalma: bedava tabanca ve sınırsız yedek mermi yoktur; mermiler çeşidine göre çantada durur (Hayatta.MM9 ...). */
    var strict = false
    val ammo = IntArray(4)
    /** Kaçıncı olarak elendi (0: yaşıyor) ve öleli kaç saniye oldu. */
    var rank = 0
    var goneT = 0f
    /** Bindiği araç; yerden eşya alırken eğildiği süre. */
    @Volatile var car: Arac? = null
    var takeT = 0f
    var bumpT = 0f
    /** Uzaktaki bot seyrek güncellenir: biriken süre. */
    var owed = 0f
    val side: Weapon get() = sidearm ?: if (strict) Weapons.fist else Weapons.pistol
    fun sync() { for (s in 0..1) { val c = (if (s == 1) primary else sidearm)?.let { Hayatta.cal(it) } ?: -1; reserve[s] = if (c >= 0) ammo[c] else 0 } }
    val mag = intArrayOf(0, 0, 1, 1)
    val reserve = IntArray(4)
    /** Elinde bıçak var ya da eli boş. */
    val melee get() = slot >= 2 || strict && (if (slot == 1) primary == null else sidearm == null)
    /** Flaş bombasıyla kör kalan sürenin kalanı (bot). */
    var blindT = 0f
    var cooldown = 0f
    var reloadT = 0f
    var reloadStage = 0
    var spreadHeat = 0f
    var stepDist = 0f
    var walkPhase = 0f
    // Aynı Wi-Fi'de oyun: maçtaki sıra, kaçıncı canı, kimin yönettiği (0 kuran, -1 bot) ve ağdan gelen son yer
    var nid = 0
    var life = 0
    var owner = -1
    /** Yeri ağdan gelir: burada yürütülmez. */
    var net = false
    var tx = 0f
    var ty = 0f
    var tz = 0f
    var tyaw = 0f
    var tpitch = 0f
    var tAge = 0f
    var wasRel = false
    var deadT = 0f
    /** Vurulma sarsıntısı: kalan süre, merminin gittiği yön (gövdeye göre: x sağ, z arka) ve yer (1 bacak, 2 gövde, 3 kafa). */
    var hitT = 0f
    var hitX = 0f
    var hitZ = 0f
    var hitPart = 2
    // Vuruluşun gövdeye etkisi: yaylı savrulma (sağ, arka, burulma) ve hızları
    var flX = 0f
    var flZ = 0f
    var flT = 0f
    var flVX = 0f
    var flVZ = 0f
    var flVT = 0f
    /** Bacaktan vurulunca topallama (0..1, geçer) ve hangi bacak (1 sağ, -1 sol). */
    var limp = 0f
    var limpSide = 1f
    /** Üniformadaki kan lekeleri: dinlenme duruşunda x, y, z ve yarıçap (en çok üç tane). */
    val blots = FloatArray(12)
    var blotN = 0
    /** Öldüren darbe: yönü, hızı, yukarı itmesi, kasların çözülme süresi; ölürkenki hız. Yığılan beden (Beden). */
    val fallBy = FloatArray(7)
    @Volatile var doll: Beden? = null
    /** Çizici: son yaşadığı duruşun kemikleri, dönüklüğü ve ne kadar eski olduğu. */
    var lastM: FloatArray? = null
    var lastYaw = 0f
    var lastAge = 9f
    /** Dışarıdan görünen geri tepme (1'den söner) ve namlunun ısısı. */
    var jolt = 0f
    var flashWas = 0f
    var barrel = 0f
    var fumeT = 0f
    /** Düşüş hareketi (araclar/olum_klipleri.py). */
    var deathClip = "death"
    var flash = 0f
    /** Namlu alevinin bu atıştaki dönüşü. */
    var flashRot = 0f
    /** Elle kurulan silahta kovan, pompa/sürgü çekilince çıkar. */
    var shellPend = false
    var pumping = false
    /** Taşınan bombalar: el bombası, sis, flaş. */
    val nades = IntArray(3)
    // Paraşüt türü
    /** Hava.GROUND yerde, IN_PLANE uçakta, FALLING serbest düşüşte, CHUTE paraşütle iniyor. */
    @Volatile var air = 0
    /** Paraşütün açıklığı (0..1); yere inince yeniden söner. */
    var open = 0f
    /** Paraşütün kendiliğinden açılacağı yükseklik. */
    var openAt = 32f
    /** Havadayken gövdenin yönü ve paraşütle birlikte yatması (derece): öne ve sağa artı; hızları (sarkaç gibi salınır). */
    var airYaw = 0f
    var leanF = 0f
    var leanR = 0f
    var leanVF = 0f
    var leanVR = 0f
    /** Paraşütte gövdenin uzanması (derece: 0 dik, 90 yatay) ve hızı; dive: düşüşte baş aşağı dalış, paraşütte ileri yüklenme 0..1, brake: frenleme 0..1, low: yerden yükseklik. */
    var tilt = 0f
    var tiltV = 0f
    var dive = 0f
    var brake = 0f
    /** Paraşütün dönüş hızı (radyan/sn) ve çekilen ip (-1 sol .. 1 sağ). */
    var yawV = 0f
    var steer = 0f
    var low = 99f
    /** Yere yeni inenin çöküp doğrulması: kalan süre. */
    @Volatile var landT = 0f
    /** Sağlık malzemeleri: ağrı kesici, sargı bezi, sağlık kiti. */
    val meds = IntArray(3)
    /** Kullanılan malzeme (-1 yok) ve bitmesine kalan süre. */
    @Volatile var healKind = -1
    @Volatile var healT = 0f
    /** Kask ve yeleğin seviyesi (0 yok, 1..3) ve kalan dayanıklılığı (paraşüt türü). */
    @Volatile var helmet = 0
    @Volatile var vest = 0
    @Volatile var helmetHp = 0f
    @Volatile var vestHp = 0f
    /** Paraşüt türünde yuvalardaki silahların dürbünü (Weapons.ZOOM sırası, -1 yok) ve çantanın seviyesi. */
    val fit = intArrayOf(-1, -1)
    @Volatile var bag = 1
    /** Silah değiştirme: eldeki, bırakılan ve başlayalı geçen süre (-1: değişmiyor). Yeni silah çekilince kurulur. */
    var held: Weapon? = null
    var oldGun: Weapon? = null
    @Volatile var drawT = -1f
    var rack = false
    /** Eldekinin sırta konduğu ve yenisinin öne geldiği an (saniye). */
    var outT = 0.28f
    var inT = 0.56f
    /** Ateş ettikten sonra silahı bir süre hedefe doğrulu tutar. */
    var fireT = 0f
    // Çizici: koşarken gövdenin gidilen yöne dönüklüğü, silahın çapraz taşınması
    var bodyOff = 0f
    var carry = 0f
    /** Gövdenin eğilmesi, silah hazırda beklerken yana dönmesi, dönerken içe yatması (radyan). */
    var bendE = 0f
    var bendD = 0f
    var bank = 0f
    var lastWay = 0f
    var sway = 0f
    /** Silahların sırtta duracağı çantanın seviyesi. */
    var bagSeen = 2
    /** Koşunun gövdeye yansıması: yaylanma payı, dönüş hızı, kalkış/duruş eğilmesi. */
    var runK = 0f
    var bodyV = 0f
    var speedWas = 0f
    var pushK = 0f
    /** Zıpladı, henüz yere değmedi (dışarıdan bakarken bacakları toplanır). */
    var hop = false
    var fullRun = false
    var tuck = 0f
    /** Havada düz uzanıp ileri süzülme 0..1. */
    var glide = 0f
    var vaporT = 0f
    /** Yaptığı hareket (Career.MOVES; -1: yok), kaçıncı saniyesi ve başlarken baktığı yön. */
    @Volatile var emote = -1
    var emoteT = 0f
    var emoteYaw = 0f
    /** Giydiği kıyafet (Career.KITS numarası). */
    var look = 0
    /** Ağrı kesicinin henüz vermediği can. */
    var regen = 0f
    var gasT = 0f
    var grenades: Int
        get() = nades[0]
        set(v) { nades[0] = v }
    /** Otomatik silahı tek tek ateşleme (oyuncu seçer). */
    var singleMode = false
    /** 0: oyuncunun takımı, 1: rakip takım. */
    var team = 0
    /** Silah yarışındaki basamak; yeniden doğmaya ve doğunca korunmanın bitmesine kalan süre. */
    var level = 0
    var respT = 0f
    @Volatile var protT = 0f
    /** Bot zekâsı (oyuncuda null). */
    var ai: Brain? = null
    /** Oyuncunun bu rakibi son duyduğu/gördüğü süre (küçük haritada gösterilir). */
    var seenT = 0f
    // Çizici için animasyon durumu
    var animT = 0f
    var clip = ""
    /** Bir önceki duruş: yenisine yumuşak geçiş için. */
    var prevClip = ""
    var prevT = 0f
    var fadeT = 0f
    var fadeLen = 0.18f
    /** Bacakların gövdeye göre dönüklüğü (yana yürürken) ve geri geri yürüyüş. */
    var legYaw = 0f
    var backward = false
    /** Gövdeye göre gidilen taraf: 0 ileri, 1 sağ, 2 geri, 3 sol (her birinin kendi adımları var). */
    var side4 = 0
    val alive get() = hp > 0f

    val weapon: Weapon get() = if (slot == 3) Weapons.fist else if (slot == 2) Weapons.knife else if (slot == 1) primary ?: side else side
    val height get() = (1.78f - 0.48f * crouch).let { it + (LOW_H - it) * prone * prone * (3f - 2f * prone) }
    val eyeY get() = y + height - 0.12f - 0.07f * abs(peek)
    /** Köşeden eğilme: -1 sola, 1 sağa. peekWant: istenen. */
    @Volatile var peek = 0f
    var peekWant = 0f
    /** Eğilince başın yana kayması (metre). */
    val peekOff get() = if (peek == 0f) 0f else peek * Game.PEEK * (1f - 0.22f * crouch)
    val eyeX get() = x + cos(yaw) * peekOff
    val eyeZ get() = z + sin(yaw) * peekOff
    /** Bu yükseklikteki gövde parçasının kayması: bacak yerinde kalır, baş en çok kayar. */
    fun peekAt(py: Float) = if (peek == 0f) 0f else peekOff * (((py - y) / height - 0.35f) / 0.57f).coerceIn(0f, 1f)
    val speedNow get() = sqrt(vx * vx + vz * vz)

    /** s: silahın konacağı yuva (paraşüt türünde makineli de yedek yuvaya konur). */
    fun give(w: Weapon, s: Int = w.slot) {
        if (s == 0) {
            sidearm = if (w === Weapons.pistol && !strict) null else w
            mag[0] = w.mag
            reserve[0] = w.reserve
            slot = 0
        } else {
            primary = w
            mag[1] = w.mag
            reserve[1] = w.reserve
            slot = 1
        }
    }

    fun refill() {
        mag[0] = side.mag
        reserve[0] = side.reserve
        blindT = 0f
        primary?.let {
            mag[1] = it.mag
            reserve[1] = it.reserve
        }
        slot = if (primary != null) 1 else 0
    }
}

/** Bir botun kafasındakiler: durum, yol, hedef, nişan. */
class Brain {
    var state = 0
    var path = IntArray(0)
    var pathI = 0
    /** Yerinde dönüp durmayı anlamak için son bakılan yer. */
    var orbX = 0f
    var orbZ = 0f
    var orbT = 0f
    var goalX = 0f
    var goalZ = 0f
    var react = 0f
    var burst = 0
    var pause = 0f
    var strafe = 1f
    var strafeT = 0f
    var lastX = 0f
    var lastZ = 0f
    var lostT = 0f
    var engageT = 0f
    var lookT = 0f
    var stuckT = 0f
    var nadeT = 0f
    var visT = 0f
    var holdT = 0f
    var holdYaw = 0f
    var hearT = 0f
    var stuckN = 0
    var slideT = 0f
    var slideX = 0f
    var slideZ = 0f
    var seenY = -1f
    var target: Fighter? = null
    var aimYaw = 0f
    var aimPitch = 0f
    /** Bomba kurma/imha için geçen süre, güzergâh çeşidi, savunduğu bölge. */
    var useT = 0f
    var route = 0
    var site = 0
    /** Paraşütle ineceği yer ve uçaktan atlamadan önce beklediği süre. */
    var dropX = 0f
    var dropZ = 0f
    var gunT = 0f
    /** Hayatta kalma: peşinde olduğu eşya, yerdekilere bakma ve alanı düşünme aralığı. */
    var want: Any? = null
    var lootT = 0f
    var zoneT = 0f
    /** Tehlike: son vurulma ya da görülmeden sonra geri sayar. Siper arama aralığı ve sipere koşma süresi. */
    var dangerT = 0f
    var coverT = 0f
    var fleeT = 0f
}

/** Ekrandan gelen dokunuşlar (arayüz iş parçacığı yazar, oyun döngüsü okur). */
class Input {
    @Volatile var moveX = 0f
    @Volatile var moveY = 0f
    /** Yürüme çubuğu sonuna kadar sürüklendi: koşar. */
    @Volatile var run = false
    @Volatile var fire = false
    @Volatile var aim = false
    @Volatile var crouch = false
    @Volatile var prone = false
    /** Köşeden eğilme: -1 sola, 0 düz, 1 sağa. */
    @Volatile var peek = 0
    /** Bomba kurma / imha düğmesi basılı mı? */
    @Volatile var use = false
    private val lock = Any()
    private var dx = 0f
    private var dy = 0f
    val commands = ConcurrentLinkedQueue<Int>()
    /** Büyük haritada işaretlenen yer (MARK komutuyla okunur). */
    @Volatile var markX = 0f
    @Volatile var markZ = 0f
    /** Yakındakiler listesinden dokunulan eşya (TAKE komutuyla alınır). */
    @Volatile var item: Any? = null

    fun look(ddx: Float, ddy: Float) = synchronized(lock) { dx += ddx; dy += ddy }
    fun takeLook(out: FloatArray) = synchronized(lock) { out[0] = dx; out[1] = dy; dx = 0f; dy = 0f }

    companion object {
        const val RELOAD = 1
        const val JUMP = 2
        const val SWAP = 3
        const val READY = 4
        const val TO_MENU = 5
        const val GRENADE = 6
        const val FIRE_MODE = 7
        const val SLOT_PRIMARY = 8
        const val SLOT_PISTOL = 9
        const val SLOT_KNIFE = 41
        /** Yerdeki silahı al. */
        const val PICK = 42
        /** Uçaktan atla / paraşütü aç. */
        const val LEAP = 43
        /** Silahı bırak: boş el. */
        const val SLOT_HANDS = 44
        /** Haritada yer işaretle / işareti kaldır. */
        const val MARK = 45
        const val UNMARK = 46
        /** Sağlık malzemesi kullan: + tür (0 ağrı kesici, 1 sargı, 2 kit). */
        const val HEAL = 60
        /** Bombalar: 97 el, 98 sis, 99 flaş. */
        const val BUY_NADE = 97
        const val CANCEL_NADE = 40
        const val SPEC_NEXT = 35
        const val SPEC_PREV = 36
        const val START_EASY = 10
        const val START_MED = 11
        const val START_HARD = 12
        const val TEAM = 20 // + takım boyu - 1 (1v1 .. 4v4)
        const val MODE = 24 // + oyun türü (Game.NORMAL .. Game.RACE)
        const val MAP = 50 // + harita numarası
        const val BUY = 100 // + silah numarası
        /** Dürbün tak / sök: + yuva * 10 + dürbün + 1 (0: sök). */
        const val OPTIC = 200
        /** Yerdeki eşyayı al (item) ve araca bin / in. */
        const val TAKE = 300
        const val CAR = 301
        /** Silahı yere bırakır: + yuva (0 yedek, 1 ana). */
        const val THROW = 302
        /** Yanındaki açık ev kapısını kapatır. */
        const val DOOR = 305
        /** Hareket yap: + hareket numarası. */
        const val EMOTE = 360
        /** Çantadaki eşyayı yere bırakır: + malzeme numarası (Hayatta.AMMO...). */
        const val SHED = 320
    }
}

/** Kurulan bomba: kimde, nerede, patlamasına ne kaldı. */
class Bomb {
    @Volatile var state = NONE
    var carrier: Fighter? = null
    /** Şu anda kuran ya da imha eden. */
    var user: Fighter? = null
    var planter: Fighter? = null
    @Volatile var x = 0f
    @Volatile var y = 0f
    @Volatile var z = 0f
    var yaw = 0f
    @Volatile var fuse = 0f
    var beepT = 0f
    /** Işığın yanıp sönmesi. */
    var blink = 0f
    var site = 0
    /** Oyuncu kurulu bombanın yerini biliyor mu (kendi kurdu ya da gözüyle gördü)? */
    @Volatile var seen = false
    /** Kuranın / imha edenin kaçıncı saniyede olduğu: el hareketleri ve ekrandaki rakamlar buna bağlı. */
    @Volatile var useT = 0f
    /** Yeni kurulan bomba elden yere iner (1 -> 0). */
    var settle = 0f

    companion object {
        const val NONE = 0
        const val CARRIED = 1
        const val DROPPED = 2
        const val PLANTED = 3
        const val DEFUSED = 4
        const val EXPLODED = 5
    }
}

/** Ekranda yeri gösterilen nokta (bomba bölgesi, bomba); ekran konumunu çizici hesaplar. */
class Mark(val label: String) {
    var x = 0f
    var y = 0f
    var z = 0f
    @Volatile var show = false
    @Volatile var on = false
    @Volatile var sx = 0f
    @Volatile var sy = 0f
    @Volatile var dist = 0f
}

/** Mermi izi. İlk çizimden önce gerçek yüzeye oturtulur (Surfaces.settle). ghost: görünmeyen çarpışma kutusuna değdi. */
class Impact(var x: Float, var y: Float, var z: Float, var nx: Float, var ny: Float, var nz: Float,
             val dx: Float, val dy: Float, val dz: Float, val t: Float, val ghost: Boolean, val mat: Float) {
    var life = 25f
    var ready = false
    var kind = 0
    /** Küçük eşya: iz daha küçük çizilir. */
    var item = false
    /** Araçtaki iz: aracın kendi ekseninde durur, onunla birlikte gider. */
    var car: Arac? = null
    val at = FloatArray(6)
    val roll = Random.nextFloat() * 6.283f
    val size = 0.85f + Random.nextFloat() * 0.3f
}
class Grenade(var x: Float, var y: Float, var z: Float, var vx: Float, var vy: Float, var vz: Float, val owner: Fighter, val kind: Int = 0) {
    var fuse = 2.2f
    var spin = 0f
    /** Sabit adımlı hesap için biriken süre. */
    var acc = 0f
    /** Ağa bildirildi ya da ağdan geldi. */
    var told = false
    fun set(o: Grenade) { x = o.x; y = o.y; z = o.z; vx = o.vx; vy = o.vy; vz = o.vz }
}
/** Yere düşen silah, içinde kalan mermisiyle: açılar derece. */
class Drop(val w: Weapon, var x: Float, var y: Float, var z: Float, var yaw: Float, var mag: Int = w.mag, var reserve: Int = w.reserve) {
    var vx = 0f
    var vy = 0f
    var vz = 0f
    var pitch = 0f
    var roll = 0f
    /** Yan yattığı taraf. */
    var side = 90f
    var spin = 0f
    var rest = false
    /** Paraşüt adasında evin içinde duran silah. */
    var house = false
    /** Üstündeki dürbün (-1: yok). */
    var optic = -1
    /** Ağdaki numarası ve son bildirilen mermisi. */
    var id = 0
    var told = 0
    /** Oyuncu kendi eliyle attı: kendiliğinden geri alınmaz. */
    var shed = false
}
/** Açılmış sis bombası: içinden ve arkasından görülmez. */
class Cloud(val x: Float, val y: Float, val z: Float) {
    var life = 0f
    /** Görüşü kesen yarıçap: hızla büyür, sonunda dağılır. */
    val r get() = R * min(1f, 0.25f + life) * min(1f, (LIFE - life) / 2f).coerceAtLeast(0f)
    companion object {
        const val R = 3f
        const val LIFE = 14f
    }
}
/** Silahtan fırlayan boş kovan: 0 tabanca/makineli, 1 tüfek, 2 pompalı, 3 keskin nişancı. */
class Casing(var x: Float, var y: Float, var z: Float, var vx: Float, var vy: Float, var vz: Float, val kind: Int, val mine: Boolean) {
    var life = 9f
    var yaw = Random.nextFloat() * 6.28f
    var pitch = 0f
    var spinY = (Random.nextFloat() - 0.5f) * 24f
    var spinP = 14f + Random.nextFloat() * 16f
    var bounces = 0
    var rest = false
}
/** Patlamanın yerde bıraktığı is. */
class Scorch(val x: Float, val y: Float, val z: Float) { var life = 20f }
/** Patlayan araçtan fırlayan yanık teker. */
class Shard(val kind: Int, val wheel: Int, var x: Float, var y: Float, var z: Float, var vx: Float, var vy: Float, var vz: Float, val r: Float) {
    var yaw = Random.nextFloat() * 6.283f
    var spin = 0f
    /** 0 dik yuvarlanıyor .. 1 yan yatmış. */
    var lie = 0f
    var life = 60f
}
class Blast(val x: Float, val y: Float, val z: Float) { var life = 0f }
/** Kan damlası: havada uçar, yere ya da duvara değince leke olur. */
class Blood(var x: Float, var y: Float, var z: Float, var vx: Float, var vy: Float, var vz: Float) {
    var nx = 0f
    var ny = 1f
    var nz = 0f
    var rot = Random.nextFloat() * 6.283f
    var tile = Fx.SPLAT
    var life = 6f
    var stuck = false
    var size = 0.03f
}
/** Rakibin üstünde yükselen hasar sayısı; ekran konumunu çizici hesaplar. */
class DmgText(val x: Float, val y: Float, val z: Float, val amount: Int, val head: Boolean) {
    var life = 1.1f
    @Volatile var sx = 0f
    @Volatile var sy = 0f
    @Volatile var visible = false
}
/** Sağ üstteki "kim kimi neyle vurdu" satırı. */
class Feed(val killer: String, val killerTeam: Int, val how: String, val victim: String, val victimTeam: Int, val icon: Int, val head: Boolean) { var life = 6f }
/** Oyuncunun uzanabildiği eşya: listede görünen adı ve simgesi (malzeme numarası ya da 100 + silah). */
class Near(val item: Any, val name: String, val sub: String, val icon: Int, val dist: Float, val useful: Boolean)
class Tracer(val x0: Float, val y0: Float, val z0: Float, val x1: Float, val y1: Float, val z1: Float) { var life = 0.05f }

class Game(private val sounds: Sounds, map: Int = World.CARSI) {

    companion object {
        const val MENU = 0
        const val BUY = 1
        const val LIVE = 2
        const val ROUND_END = 3
        const val MATCH_END = 4
        const val WIN_ROUNDS = 5
        const val BUY_TIME = 12f
        const val ROUND_TIME = 105f
        const val R = 0.3f
        /** Menü görüntüsü: kamera x, z, bakış, asker x, z, yön, kamera yüksekliği farkı, eğim. */
        private val MENU_VIEW = arrayOf(
            floatArrayOf(13.4f, 11.4f, 2.4f, 14.38f, 14.17f, 5.992f, 0f, 0.03f),
            floatArrayOf(42f, 40f, -2.2f, 39.29f, 40.86f, 1.392f, 0f, 0.03f),
            floatArrayOf(16f, 9.6f, 1.3f, 18.91f, 9.99f, 4.892f, 0f, 0.03f),
            floatArrayOf(31.6f, 37.2f, 0.95f, 34.47f, 36.56f, 4.54f, 0f, 0.03f),
            floatArrayOf(80f, 96f, 0.35f, 81.77f, 93.77f, 3.942f, 0f, 0.03f),
            floatArrayOf(160f, 200f, 0.35f, 161.77f, 197.77f, 3.942f, 0f, 0.03f)
        )

        // Bomba modu
        const val NORMAL = 0
        const val BOMB = 1
        /** Herkes tek: takım yok, ölen yeniden doğar, hedefe ilk ulaşan kazanır. */
        const val FFA = 2
        /** Takım savaşının yalnız tabancayla oynananı. */
        const val PISTOL = 3
        /** Silah yarışı: herkes tek; her öldürmede sıradaki silaha geçilir, son silahla vuran kazanır. */
        const val RACE = 4
        /** Paraşüt: herkes tek; uçaktan atlanır, çevre zehirli gaz, gökten yardım sandığı iner. Yalnız adada oynanır. */
        const val DROP = 5
        /** Hayatta kalma: 50 kişi silahsız iner, eşyasını evlerden toplar; alan daralır, tek can vardır. */
        const val SURVIVE = 6
        const val MODES = 7
        val MODE_NAMES = arrayOf("Takım savaşı", "Bomba kurma", "Herkes tek", "Sadece tabanca", "Silah yarışı", "Paraşüt", "Hayatta kalma")
        /** Yarıştaki silahların sırası (Weapon.id); sonuncusu bıçak. */
        val LADDER = intArrayOf(7, 1, 8, 2, 3, 9, 4, 6, 0, 10)
        const val RESPAWN = 3.5f
        const val PROTECT = 3f
        const val FFA_TIME = 360f
        const val RACE_TIME = 600f
        const val FFA_MONEY = 16000
        fun isSolo(m: Int) = m == FFA || m == RACE || m == DROP || m == SURVIVE
        /** Gazda ölenin öldürme satırındaki simgesi. */
        const val I_GAS = 13
        const val I_CAR = 19
        /** Patlayan aracın hasar verdiği uzaklık (gövdesinden). */
        const val BLOW_R = 6.5f
        /** Yerden eşya alırken eğilme süresi ve eşyanın ele geçtiği an. */
        const val TAKE_LEN = 0.5f
        const val TAKE_AT = 0.24f
        const val TAKE_R = 1.9f
        /** Kendiliğinden toplama uzaklığı, pencereden geçme ve kapıyı açıp binme süresi. */
        const val AUTO_R = 1.45f
        const val VAULT = 1.10f
        // Pencereden geçişin yolu (araclar/tirmanma.py): ayakların pervaza uzaklığı; başın ayaklardan yüksekliği ve önde oluşu; bakış
        val VAULT_Z = floatArrayOf(0.528f, 0.506f, 0.463f, 0.433f, 0.402f, 0.355f, 0.296f, 0.218f, 0.124f, 0.030f, -0.069f, -0.174f, -0.282f, -0.393f, -0.496f, -0.579f, -0.642f, -0.695f, -0.720f)
        val VAULT_H = floatArrayOf(1.630f, 1.595f, 1.520f, 1.454f, 1.403f, 1.470f, 1.585f, 1.644f, 1.681f, 1.700f, 1.711f, 1.718f, 1.713f, 1.638f, 1.496f, 1.313f, 1.224f, 1.269f, 1.300f)
        val VAULT_F = floatArrayOf(0.14f, 0.10f, 0.06f, 0.04f, 0.04f, 0.05f, 0.08f, 0.13f, 0.20f, 0.28f, 0.36f, 0.42f, 0.45f, 0.45f, 0.42f, 0.40f, 0.38f, 0.29f, 0.22f)
        val VAULT_P = floatArrayOf(0f, -0.35f, -0.72f, -0.92f, -1.00f, -1.00f, -1.00f, -0.98f, -0.94f, -0.86f, -0.74f, -0.60f, -0.46f, -0.34f, -0.24f, -0.16f, -0.10f, -0.04f, 0f)
        /** Pervazın kliple aynı olan yüksekliği. */
        const val VAULT_S = 0.883f
        fun along(a: FloatArray, t: Float): Float { val q = t.coerceIn(0f, 1f) * (a.size - 1); val i = min(a.size - 2, q.toInt()); return a[i] + (a[i + 1] - a[i]) * (q - i) }
        const val ROUNDS = 10
        const val HALF = 5
        const val BOMB_ROUND = 120f
        const val BOMB_FUSE = 40f
        const val PLANT_TIME = 3.5f
        const val DEFUSE_TIME = 6f
        // Tuşlara basma ve kablo koparma anları (saniye): araclar/handpose.py PLANT ve DEFUSE ile aynı olmalı
        val PLANT_KEYS = floatArrayOf(0.70f, 1.05f, 1.40f, 1.75f, 2.10f, 2.45f, 2.85f)
        val DEFUSE_KEYS = floatArrayOf(0.80f, 1.15f, 1.50f, 1.85f, 2.20f, 2.55f)
        val WIRE_CUTS = floatArrayOf(3.30f, 4.00f, 4.70f, 5.40f)
        const val BLAST_R = 20f

        // Anonslar (Sounds.mission)
        const val M_PLANT = 0
        const val M_DEFUSE = 1
        const val M_PLANTED = 2
        const val M_DEFUSED = 3
        const val M_BOOM = 4
        /** Bizim takım kurdu; rakip imha etti. */
        const val M_GOAL = 5
        const val M_FAILED = 6

        /** Seni öldüreni gösteren kameranın süresi. */
        const val KILLCAM = 5f
        /** Vurulunca gövdenin sarsılma süresi. */
        const val HIT_T = 0.34f
        /** Yerdeki silahın alınabildiği uzaklık. */
        const val PICK_R = 1.7f
        /** Üst üste öldürme sayılması için iki öldürme arasındaki en uzun süre. */
        const val STREAK_T = 7f
        /** Doldurma sesleri: şarjör çıkar, takılır, kurma kolu çekilir, bırakılır (sürenin oranı; hareketler araclar/handpose.py reload_track). */
        private val EV = floatArrayOf(0.115f, 0.575f, 0.72f, 0.81f)
        private val EV_P9 = floatArrayOf(0.095f, 0.575f, 0.72f, 0.81f)
        private val EV_HM9 = floatArrayOf(0.24f, 0.63f, 0.11f, 0.795f)
        private val EV_KARTAL = floatArrayOf(0.115f, 0.575f, 0.695f, 0.815f)
        fun reloadEv(id: Int) = when (id) { 0, 7 -> EV_P9; 1 -> EV_HM9; 4 -> EV_KARTAL; else -> EV }

        /** Pimi çekilen bombanın patlama süresi: elde tutulan zaman da sayılır. */
        const val FUSE = 6f
        /** Fırlatmada bombanın elden çıktığı an ve ondan sonra kolun inişi (araclar/handpose.py THROW ile aynı). */
        /** Omuz kamerası: gözün üstü, sağı ve arkası (metre). */
        /** Yürüme ve ileri koşu, normal hızın katı. */
        const val WALK = 0.46f
        /** Tam koşu: küçük haritalarda ve paraşüt adasında (saniyede yaklaşık 4,8 ve 5,3 metre). */
        const val SPRINT = 1.16f
        const val SPRINT_FAR = 1.29f
        const val TP_UP = 0.30f
        /** Köşeden eğilince başın yana kayması. */
        const val PEEK = 0.44f
        /** Mermi bu kadarını atıldığı anda alır; ötesini kendi hızıyla uçar: koşan uzak hedefin biraz önüne sıkılır. */
        const val LEG = 32f
        const val BULLET_FAR = 450f
        /** Hareketlerin süresi (klip boyu, saniye). */
        val MOVE_T = floatArrayOf(2.33f, 2.66f, 2.13f, 2.03f, 2.26f, 4.53f, 5.06f, 1.46f, 1.86f, 3.33f)
        /** Paraşüt türünde inilen silahlar ve evlerde bulunanlar. */
        private val KIT_NEAR = intArrayOf(1, 21, 1, 21, 22, 23)
        private val KIT_FAR = intArrayOf(4, 24)
        private val HOUSE_GUNS = intArrayOf(20, 22, 21, 23, 24, 2, 3, 8, 9, 6)
        /** Sürünme hızı (m/sn; araclar/surunme.py HIZ, Renderer.GAIT_V). */
        const val CRAWL = 0.95f
        const val TP_SIDE = 0.58f
        const val TP_BACK = 4.0f
        const val THROW_OUT = 0.20f
        const val THROW_END = 0.52f
        const val THROW_SPEED = 15f
        const val NADE_STEP = 0.01f
        /** Bıçak savurma süresi ve bıçağın değdiği an. */
        const val STAB = 0.5f
        const val STAB_HIT = 0.15f
        /** Yumruk: süresi ve elin hedefe vardığı an (araclar/handpose.py PUNCH ile aynı). */
        const val PUNCH = 0.42f
        const val PUNCH_HIT = 0.13f
        const val KILL_POP = 2.2f

        // Silah değiştirme: eski silah sırta gider, yenisi alınır, kurma kolu çekilip bırakılır (saniye)
        const val DRAW_OUT = 0.28f
        const val DRAW_IN = 0.56f
        /** İlk yardım seslerinin anları (hareketin payı): hap: kapak, çalkalama, dökme, yutma; sargı: dört tur, yırtma; iğne: kapak, iki fiske, batma, basma, çekme. */
        private val HEAL_AT = arrayOf(floatArrayOf(0.06f, 0.24f, 0.44f, 0.70f), floatArrayOf(0.13f, 0.31f, 0.49f, 0.67f, 0.86f), floatArrayOf(0.03f, 0.12f, 0.17f, 0.335f, 0.40f, 0.72f))
        /** Paraşüt türünde kurma yoktur; silah omzun üstünden sırta gidip gelir. */
        const val DROP_OUT = 0.60f
        const val DROP_IN = 1.24f
        fun rackLen(w: Weapon) = if (w.slot >= 2) 0f else if (w.scope) 1.0f else 0.62f
        /** Kolun çekildiği ve bırakıldığı an (kurma süresinin oranı; çizimdeki hareketle aynı: Renderer.rackPose). */
        private val RACK = floatArrayOf(0.30f, 0.47f)
        private val RACK_HM9 = floatArrayOf(0.30f, 0.62f)
        private val RACK_PM12 = floatArrayOf(0.40f, 0.76f)
        private val RACK_KARTAL = floatArrayOf(0.25f, 0.55f)
        fun rackEv(w: Weapon) = if (w.scope) RACK_KARTAL else if (w.pellets > 1) RACK_PM12 else if (w.like == 1) RACK_HM9 else RACK
        const val FLASH_R = 17f

        // Telsiz konuşmaları
        const val V_KILL = 0
        const val V_HURT = 1
        const val V_HELP = 2
        const val V_NADE = 3
        const val V_GO = 8

        private val OUR_NAMES = listOf("Murat", "Emre", "Kaan", "Serkan", "Barış", "Onur", "Tuna", "Yiğit")
        private val THEIR_NAMES = listOf("Kurt", "Çakal", "Duman", "Pençe", "Barut", "Poyraz", "Gölge", "Bozkır")

        const val B_PATROL = 0
        const val B_HUNT = 1
        const val B_FIGHT = 2
    }

    @Volatile var world = World(map)
        private set
    /** Menüde seçilen harita; bomba modu yalnız büyük haritalarda oynanır. */
    @Volatile var wantMap = map
    val nextMap get() = if (wantMode == SURVIVE) World.KARAYEL else if (wantMode == DROP) World.ADA else if (wantMap >= World.ADA || wantMode == BOMB && wantMap == World.CARSI) World.MEYDAN else wantMap
    /** Ana menüde kameranın önünde duran asker. */
    val menuMan = Fighter().also { it.primary = Weapons.byId(2); it.slot = 1 }
    /** Oyuncunun kariyeri (yoksa puan tutulmaz) ve bu maçta yaptıkları. */
    @Volatile var career: Career? = null
    val tally = Career.Tally()
    private var tallied = true
    /** Kariyer sayfasında denenen kaplama ve kıyafet; -1: takılı olan. */
    @Volatile var tryGun = -1
    @Volatile var tryKit = -1
    /** Lobideki asker: ortada mı, parmakla ne kadar döndürüldü. */
    @Volatile var menuMid = true
    @Volatile var menuTurn = 0f
    private var menuK = 1f
    fun showMove(i: Int) { menuMan.emoteT = 0f; menuMan.emote = i }
    val lookGun: Int get() = if (phase == MENU && tryGun >= 0) tryGun else career?.skin ?: 0
    val lookKit: Int get() = if (phase == MENU && tryKit >= 0) tryKit else career?.kit ?: 0

    /** Maçın puanını bir kez yazar. full: sonuna kadar oynandı. */
    private fun settle(full: Boolean) {
        if (tallied) return
        tallied = true
        val k = career ?: return
        if (!full && tally.kills == 0 && tally.bombs == 0 && tally.rounds == 0) return
        val place = if (ffa) ranking().indexOf(player) + 1 else 0
        val g = k.finish(tally, full, if (ffa) champion === player else pScore > bScore, difficulty, if (ffa && fighters.size > 4) place else 0, hava)
        k.last = if (full) g else null
        if (full && g.toLevel > g.fromLevel) sounds.medal(3)
    }

    /** Seçili oyun türü (menüde) ve oynanan maçınki. */
    @Volatile var wantMode = NORMAL
    @Volatile var mode = NORMAL
    /** Harita yükleniyor yazısı; birkaç kare sonra maç başlar. */
    @Volatile var loading = 0
    private var loadDiff = 1
    val bomb = Bomb()
    /** Bombayı kuran takım (ilk 5 round oyuncununki). */
    @Volatile var atkTeam = 0
    private var planSite = 0
    /** Oyuncunun şu an yapabileceği: 0 yok, 1 kur, 2 imha et; ve ilerlemesi (0..1). */
    @Volatile var canUse = 0
    /** Yanındaki arkadaşın bombayla uğraşırken görünen yazı. */
    @Volatile var useHint = ""
    @Volatile var useFrac = 0f
    private var useT = 0f
    /** Round başındaki görev yazısının kalan süresi. */
    @Volatile var taskT = 0f
    private var missionT = 0f
    private var missionId = 0
    /** Çizici yeni haritayı ekran kartına yükleyene kadar false. */
    @Volatile var mapReady = true
    val marks = arrayOf(Mark("A"), Mark("B"), Mark("BOMBA"), Mark("SANDIK"), Mark("İŞARET"))
    val attacking get() = player.team == atkTeam
    /** Takımsız türler. */
    val ffa get() = isSolo(mode)
    /** Uçakla gelinen, gazlı türler. */
    val hava get() = mode == DROP || mode == SURVIVE
    /** Zehirli gazın sınırı. */
    val zone = Zone()
    private fun zoneRest() { if (world.id == World.KARAYEL) zone.fixed(world.cx, world.cz, Zone.START) else zone.fixed(Hava.CX, Hava.CZ, Hava.GAS_R) }
    init { zoneRest() }
    /** Herkes tek: kazanmak için gereken öldürme. */
    val goal get() = if (mode == DROP) Hava.GOAL else 5 + teamSize * 5
    /** Şu an silah satın alınabilir mi? Herkes tek türünde ölüyken ve doğunca korunurken de. */
    val canBuy get() = mode != RACE && !hava && (phase == BUY || mode == FFA && phase == LIVE && (!player.alive || player.protT > 0f))
    /** Takımsız türde sıralama: en iyiden kötüye. */
    fun ranking(): List<Fighter> = if (mode == SURVIVE) fighters.sortedWith(compareBy<Fighter> { if (it.alive) 0 else it.rank }.thenByDescending { it.kills }) else fighters.sortedWith(compareByDescending<Fighter> { if (mode == RACE) it.level else it.kills }.thenBy { it.deaths })
    /** Takımsız maçın birincisi. */
    @Volatile var champion: Fighter? = null
    val roundTime get() = if (mode == BOMB) BOMB_ROUND else if (mode == FFA) FFA_TIME else if (mode == RACE) RACE_TIME else if (mode == DROP) Hava.TIME else if (mode == SURVIVE) Zone.TOTAL + 60f else if (world.big) 150f else ROUND_TIME
    val input = Input()
    val player = Fighter()
    /** Oyuncu dahil sahadaki herkes. */
    val fighters = java.util.concurrent.CopyOnWriteArrayList<Fighter>().also { it.add(player) }
    /** Takım boyu: 1 → 1v1, 4 → 4v4. */
    @Volatile var teamSize = 1

    @Volatile var phase = MENU
    var phaseT = 0f
    var round = 0
    var pScore = 0
    var bScore = 0
    var difficulty = 1
    var lastWinner = 0
    var message = ""
    var messageT = 0f
    var hurtT = 0f
    var hurtAngle = 0f
    var hitMark = 0f
    var hitHead = false
    var recoilView = 0f
    /** Henüz namluya yansımamış tepme: yukarı ve yana. */
    private var kickP = 0f
    private var kickY = 0f
    var bob = 0f
    var gunKick = 0f
    var menuSpin = 0f
    var aiming = false
    var buyOpen = false
    val feed = java.util.concurrent.CopyOnWriteArrayList<Feed>()
    /** Nişangâhın üstündeki rakibin adı. */
    @Volatile var aimName = ""

    // Ölüm kamerası: önce öldüren gösterilir, sonra yaşayan takım arkadaşları izlenir
    /** İzlenen kişi; null ise kamera oyuncunun gözünde. */
    @Volatile var spec: Fighter? = null
    var specInside = false
    var killer: Fighter? = null
    var killerHp = 0
    var killerHow = ""
    var killT = 0f
    private var specWant: Fighter? = null
    private var specYaw = 0f
    var camX = 0f
    var camY = 0f
    var camZ = 0f
    var camDX = 0f
    var camDY = 0f
    var camDZ = -1f
    private val camHit = RayHit()
    private var matchOver = false
    private var voiceT = 0f
    private var announceT = 0f
    /** Ayarlardan: bakma ve nişan alırken bakma hassasiyeti (1 = varsayılan). */
    @Volatile var lookSens = 1f
    @Volatile var aimSens = 1f
    /** Ayarlar açıkken oyun durur. */
    @Volatile var paused = false
    private var pendX = 0f
    private var pendY = 0f

    val impacts = ArrayList<Impact>()
    val grenades = ArrayList<Grenade>()
    val clouds = ArrayList<Cloud>()
    /** Oyuncunun gözündeki flaş: kalan süre. */
    @Volatile var flashT = 0f
    /** Kameranın sise ne kadar gömülü olduğu (0..1). */
    @Volatile var smokeIn = 0f
    /** Bıçak savurma: kalan süre. */
    var stabT = 0f
    private var stabDone = false
    /** Sıradaki yumruk sağ elle mi? */
    var punchRight = false
    val blasts = ArrayList<Blast>()
    val casings = ArrayList<Casing>()
    val scorches = ArrayList<Scorch>()
    val fx = Fx()
    /** Son çatışmanın akıcılığı (ayarlar ekranında gösterilir). */
    @Volatile var fpsAvg = 0
    @Volatile var fpsLow = 0
    @Volatile var viewW = 0

    // Oyuncunun elindeki bomba
    /** Bomba elde mi (silah yerine)? */
    @Volatile var nadeOut = false
    /** Eldeki bombanın türü (Weapons.HE / SMOKE / FLASH). */
    @Volatile var nadeKind = 0
    /** Pim çekildiyse patlamaya kalan süre, yoksa -1. */
    @Volatile var cookT = -1f
    /** Elin yukarı kalkması ve atıştan sonra kolun savrulması için sayaçlar. */
    var nadeRaise = 0f
    var throwT = 0f
    /** Fırlatma başladı, bomba hâlâ elde: kol geriye gidip öne savrulurken kalan süre (yoksa -1). */
    @Volatile var windT = -1f
    /** Bombanın izleyeceği yol: x, y, z sıralı noktalar. */
    val arc = FloatArray(3 * 180)
    var arcN = 0
    /** Çizilen silahta namlu ucu ve kovan çıkışının dünyadaki yeri (Renderer yazar). */
    val muzzlePos = FloatArray(3)
    val portPos = FloatArray(3)
    var gunDrawn = false
    val bloods = ArrayList<Blood>()
    val dmgTexts = java.util.concurrent.CopyOnWriteArrayList<DmgText>()
    var shake = 0f
    /** Yere düşen silahlar. */
    val drops = ArrayList<Drop>()
    /** Oyuncunun şu an alabileceği yerdeki silah; aynı silahsa yalnızca mermisi alınır. */
    @Volatile var pick: Drop? = null
    @Volatile var pickAmmo = false
    /** Vurulunca kameranın yana yatması ve ateş edince silahın yana savrulması. */
    var viewRoll = 0f
    /** Kalp atışı: 1'den söner. */
    @Volatile var beat = 0f
    private var beatT = 0f
    var kickSide = 0f
    /** Üst üste öldürme ve ekrandaki ödül yazısı. */
    private var streak = 0
    private var streakT = 0f
    @Volatile var award = ""
    @Volatile var awardSub = ""
    @Volatile var awardT = 0f
    @Volatile var hitKill = false
    /** Ekrandaki öldürme simgesi: kalan süre, vurulanın adı, kafadan mı, arka arkaya kaçıncı. */
    @Volatile var killPopT = 0f
    @Volatile var killPopName = ""
    @Volatile var killPopHead = false
    @Volatile var killPopN = 0
    /** Telefonu titretir: süre (ms), güç (1..255). */
    var onBuzz: ((Int, Int) -> Unit)? = null
    @Volatile var buzzOn = true
    private fun buzz(ms: Int, amp: Int) { if (buzzOn) onBuzz?.invoke(ms, amp.coerceIn(1, 255)) }
    /** Oyuncunun bulunduğu yer: 0 açık hava, 1 kapalı alan (silah yankısı). */
    var indoorK = 0f
    private var indoorT = 0f
    private val roomHit = RayHit()
    private var painT = 0f
    private var fleshT = 0f
    val tracers = ArrayList<Tracer>()
    private val rh = RayHit()
    private val SHELL_AT = floatArrayOf(0.15f, 0.32f, 0.49f, 0.66f, 0.80f, 0.87f)
    private val look = FloatArray(2)
    private var triggerHeld = false

    // ================= Maç akışı =================

    /** Maçı başlatır; gerekiyorsa önce haritayı değiştirir. */
    fun startMatch(diff: Int) {
        mode = wantMode
        if (world.id != nextMap) { mapReady = false; world = World(nextMap); zoneRest() }
        difficulty = diff
        pScore = 0
        bScore = 0
        round = 0
        // Takımları kur: oyuncu + (n-1) takım arkadaşı, karşıda n rakip
        fighters.clear()
        fighters.add(player)
        player.team = 0
        champion = null
        player.net = false
        if (nm != 0) seatAll()
        else if (ffa) for (i in 1 until (if (mode == SURVIVE) Hayatta.PEOPLE else teamSize * 2)) fighters.add(Fighter().also { b -> b.team = i; b.ai = Brain() })
        else {
            repeat(teamSize - 1) { fighters.add(Fighter().also { b -> b.team = 0; b.ai = Brain() }) }
            repeat(teamSize) { fighters.add(Fighter().also { b -> b.team = 1; b.ai = Brain() }) }
        }
        for (f in fighters) {
            f.money = if (mode == FFA) FFA_MONEY else 800
            f.level = 0
            f.strict = mode == SURVIVE
            f.ammo.fill(0)
            f.rank = 0
            f.car = null
            f.respT = 0f
            f.protT = 0f
            f.primary = null
            f.sidearm = null
            f.kills = 0
            f.deaths = 0
            f.nades.fill(0)
        }
        val ours = OUR_NAMES.shuffled()
        val theirs = (if (mode == SURVIVE) Hayatta.NAMES else THEIR_NAMES).shuffled()
        var na = 0
        var nb = 0
        for (f in fighters) {
            f.name = if (f === player) "SEN" else if (nm != 0) roster[f.nid].name else if (f.team == 0) ours[na++] else theirs[nb++]
            f.voice = if (f === player) 1f else 0.93f + Random.nextFloat() * 0.13f
        }
        matchOver = false
        settle(false)
        tally.clear()
        tallied = false
        career?.last = null
        feed.clear()
        startRound()
    }

    private fun startRound() {
        beginRound()
        if (nm == 1) tellRound()
    }

    private fun beginRound() {
        round++
        impacts.clear()
        tracers.clear()
        bullets.clear()
        grenades.clear()
        clouds.clear()
        drops.clear()
        pick = null
        streak = 0
        awardT = 0f
        viewRoll = 0f
        blasts.clear()
        casings.clear()
        scorches.clear()
        fx.clear()
        bloods.clear()
        dmgTexts.clear()
        // Her round en az bir el bombası
        for (f in fighters) { f.grenades = if (mode == RACE || mode == SURVIVE) 0 else max(f.grenades, 1); f.air = 0; f.open = 0f }
        clearDrop()
        // Doğma: oyuncunun takımı batı caddesinde, rakipler depoda ya da arka sokakta
        atkTeam = if ((round <= HALF) != flip) 0 else 1
        val enemySet = if (mode == BOMB || ffa) emptyList() else world.enemySpawns[Random.nextInt(world.enemySpawns.size)].toList().shuffled()
        var ai = 0
        var ei = 0
        val placed = ArrayList<Fighter>()
        for (f in fighters) {
            if (mode == SURVIVE) { place(f, world.cx, world.cz, 0f); f.seenT = 0f; f.clip = ""; freshBrain(f); continue }
            if (ffa) {
                val sp = freeSpot(placed)
                place(f, sp[0], sp[1], 0f)
                f.yaw = openYaw(f)
                placed.add(f)
                f.refill()
                equip(f)
                f.seenT = 0f
                f.clip = ""
                if (f.ai != null) { botBuy(f); freshBrain(f) }
                continue
            }
            val left = if (mode == BOMB) f.team == atkTeam else f.team == 0
            val sp = if (mode == BOMB) (if (left) world.attackSpawns else world.defendSpawns)[(if (f.team == 0) ai++ else ei++) % world.attackSpawns.size] else if (f.team == 0) world.allySpawns[ai++ % world.allySpawns.size] else enemySet[ei++ % enemySet.size]
            place(f, sp[0], sp[1], if (left) world.playerSpawnYaw else -1.57f)
            f.refill()
            f.seenT = 0f
            f.clip = ""
            if (f.ai == null) continue
            botBuy(f)
            freshBrain(f)
        }
        resetPlayerState()
        startBomb()
        if (hava) { startDrop(); return }
        phase = BUY
        phaseT = if (mode == RACE) 5f else BUY_TIME
        buyOpen = mode != RACE && (round == 1 || (if (mode == PISTOL) player.money >= 500 && player.sidearm == null else player.money >= 1250 && player.primary == null))
        showMsg(when (mode) {
            FFA -> "İlk $goal öldürme kazanır  •  Silahını seç"
            RACE -> "Her öldürmede silahın değişir  •  Son silah bıçak"
            else -> "ROUND $round" + (if (mode == BOMB) " / $ROUNDS" else "") + "  •  Silah satın al"
        })
    }

    private fun freshBrain(f: Fighter) {
        val b = f.ai ?: return
        b.state = B_PATROL
        b.path = IntArray(0)
        b.target = null
        b.seenY = -1f
        b.holdT = 0f
        b.hearT = 0f
        b.stuckN = 0
        b.slideT = 0f
        b.nadeT = 4f + Random.nextFloat() * 6f
        b.useT = 0f
        b.dangerT = 0f
        b.coverT = 0f
        b.fleeT = 0f
        b.route = Random.nextInt(100000)
    }

    // ================= Takımsız türler =================

    /** Doğma yeri: kimsenin görmediği, ne dibinde ne de çok uzağında rakip olan bir nokta. */
    private fun freeSpot(others: List<Fighter>): FloatArray {
        var best = world.nodes[0]
        var bestS = -1e9f
        repeat(40) {
            val n = world.nodes[Random.nextInt(world.nodes.size)]
            var near = 1e9f
            var seen = false
            for (o in others) {
                val d = dist(n[0], n[1], o.x, o.z)
                near = min(near, d)
                if (!seen && d < 45f && world.clear(n[0], 1.5f, n[1], o.x, o.y + 1.5f, o.z)) seen = true
            }
            var sc = Random.nextFloat() * 6f
            if (others.isNotEmpty()) {
                if (near < 15f) sc -= (15f - near) * 4f
                if (near > 26f) sc -= near - 26f
                if (seen) sc -= 24f
            }
            if (sc > bestS) { bestS = sc; best = n }
        }
        return best
    }

    /** Yarışta sıradaki silahı eline verir. */
    private fun equip(f: Fighter) {
        if (mode != RACE) return
        val w = Weapons.byId(LADDER[min(f.level, LADDER.size - 1)]) ?: return
        f.primary = null
        f.sidearm = null
        f.nades.fill(0)
        if (w.slot == 2) f.slot = 2 else f.give(w)
        f.reloadT = 0f
        f.shellPend = false
        f.pumping = false
        f.cooldown = 0.45f
        if (f === player) { aiming = false; input.aim = false; stabT = 0f }
    }

    private fun respawn(f: Fighter) {
        rise(f)
        if (nm == 1) tellSpawn(f)
    }

    private fun rise(f: Fighter) {
        if (mode == DROP) { redrop(f); return }
        val sp = freeSpot(fighters.filter { it !== f && it.alive })
        place(f, sp[0], sp[1], 0f)
        f.yaw = openYaw(f)
        if (mode == FFA) { f.money = FFA_MONEY; f.grenades = max(1, f.grenades) }
        // Bot arada bir silahını değiştirir
        if (f.ai != null && mode == FFA && Random.nextFloat() < 0.4f) f.primary = null
        if (f.ai != null) botBuy(f)
        f.refill()
        equip(f)
        f.protT = PROTECT
        f.seenT = 0f
        f.clip = ""
        if (f === player) resetPlayerState() else { freshBrain(f); botPickPatrol(f) }
    }

    private fun updateSolo(dt: Float) {
        for (f in fighters) {
            if (f.protT > 0f) f.protT -= dt
            if (!f.alive && mode == SURVIVE) f.goneT += dt
            else if (!f.alive) { f.respT = max(0f, f.respT - dt); if (f.respT <= 0f && nm != 2) respawn(f) }
        }
        if (buyOpen && !canBuy) buyOpen = false
        if (hava) updateHava(dt)
        if (mode == SURVIVE) updateSurvive(dt)
    }

    private fun soloDeath(f: Fighter, from: Fighter) {
        if (mode == SURVIVE) { surviveDeath(f, from); return }
        f.respT = if (mode == DROP) Hava.RESPAWN else RESPAWN
        if (f === player) killT = if (killer != null) f.respT else 0f
        if (mode == DROP) medFrom(f)
        if (phase != LIVE || from === f) return
        if (mode == RACE) {
            from.level++
            if (from.level >= LADDER.size) { endSolo(from); return }
            if (from.alive) equip(from)
            if (from === player) {
                sounds.rackBack(1.1f)
                showMsg("${from.level + 1} / ${LADDER.size}   •   " + (if (from.level == LADDER.size - 1) "Son silah: BIÇAK!" else "Yeni silah: ${Weapons.byId(LADDER[from.level])!!.name}"))
            } else if (from.level == LADDER.size - 1) showMsg("${from.name} son silaha geçti: bıçak!")
        } else if (from.kills >= goal) endSolo(from)
        else if (from.kills == goal - 1) showMsg(if (from === player) "Son bir öldürme kaldı!" else "${from.name} kazanmaya bir öldürme uzakta!")
    }

    private fun endSolo(w: Fighter) {
        if (phase != LIVE) return
        if (nm == 1) net.send(Net.pack(Net.END) { it.writeByte(2); it.writeByte(w.nid) })
        putAwayNade()
        champion = w
        lastWinner = if (w === player) 1 else 2
        for (f in fighters) { f.vx = 0f; f.vz = 0f }
        input.fire = false
        buyOpen = false
        matchOver = true
        showMsg(if (w === player) "Birinci oldun!" else "Maçı ${w.name} kazandı")
        phase = ROUND_END
        phaseT = 4f
        announceT = 1.1f
    }

    /** Yeni round tertemiz başlar: dürbün, çömelme, tepme, ateş biçimi ve ölüm kamerası önceki rounddan kalmaz. */
    private fun resetPlayerState() {
        putAwayNade()
        aiming = false
        input.aim = false
        input.crouch = false
        input.prone = false
        input.peek = 0
        player.peek = 0f
        input.fire = false
        input.use = false
        useT = 0f
        useFrac = 0f
        canUse = 0
        triggerHeld = true
        player.singleMode = false
        hurtT = 0f
        hitMark = 0f
        recoilView = 0f
        kickP = 0f
        kickY = 0f
        late.clear()
        gunKick = 0f
        shake = 0f
        pendX = 0f
        pendY = 0f
        spec = null
        killer = null
        specWant = null
        killT = 0f
        announceT = 0f
        aimName = ""
        killPopT = 0f
        flashT = 0f
        smokeIn = 0f
        stabT = 0f
        tpReset()
    }

    private fun place(f: Fighter, x: Float, z: Float, yaw: Float) {
        f.x = x
        f.z = z
        f.y = 0f
        f.yaw = yaw
        f.pitch = 0f
        f.vx = 0f
        f.vz = 0f
        f.vy = 0f
        f.hp = 100f
        f.crouch = 0f
        f.crouchWanted = false
        f.prone = 0f
        f.proneWanted = false
        f.reloadT = 0f
        f.reloadStage = 0
        f.flash = 0f
        f.shellPend = false
        f.pumping = false
        f.hurtSayT = 0f
        f.helpSaid = false
        f.cooldown = 0f
        f.deadT = 0f
        f.hitT = 0f
        f.flX = 0f; f.flZ = 0f; f.flT = 0f; f.flVX = 0f; f.flVZ = 0f; f.flVT = 0f
        f.limp = 0f
        f.blotN = 0
        f.doll = null
        f.lastAge = 9f
        f.barrel = 0f
        f.spreadHeat = 0f
        f.air = 0
        f.landT = 0f
        f.leanF = 0f
        f.leanR = 0f
        f.leanVF = 0f
        f.leanVR = 0f
        f.tilt = 0f
        f.tiltV = 0f
        f.dive = 0f
        f.glide = 0f
        f.yawV = 0f
        f.steer = 0f
        f.brake = 0f
        f.low = 99f
        f.airYaw = yaw
        f.open = 0f
        f.healKind = -1
        f.healT = 0f
        f.regen = 0f
        f.gasT = 0f
        f.goneT = 0f
        f.takeT = 0f
        f.bumpT = 0f
        f.car = null
        f.helmet = 0
        f.vest = 0
        f.hop = false
        f.held = null
        f.oldGun = null
        f.drawT = -1f
        f.fireT = 0f
        f.bodyOff = 0f
        f.bendE = 0f
        f.bendD = 0f
        f.bank = 0f
        f.carry = 0f
    }

    private fun botBuy(bot: Fighter) {
        if (mode == RACE || hava) return
        if (mode == PISTOL) {
            if (bot.sidearm == null && bot.money >= 500 && Random.nextFloat() < 0.6f) Weapons.byId(6)?.let { bot.money -= it.price; bot.give(it) }
        } else
        if (bot.primary == null) {
            val m = bot.money
            val r = Random.nextFloat()
            val id = when {
                m >= 4700 && r < 0.2f -> 4
                m >= 3300 && r < 0.42f -> 9
                m >= 2700 && r < 0.8f -> 2
                m >= 2400 -> 8
                m >= 1800 && r < 0.4f -> 3
                m >= 1250 && r < 0.75f -> 1
                m >= 900 -> 7
                m >= 500 && r < 0.3f && bot.sidearm == null -> 6
                else -> -1
            }
            Weapons.byId(id)?.let { bot.money -= it.price; bot.give(it) }
        }
        // Artan parayla flaş ya da sis
        for (k in intArrayOf(Weapons.FLASH, Weapons.SMOKE)) {
            if (bot.nades[k] == 0 && bot.money >= Weapons.NADE_PRICE[k] + 300 && Random.nextFloat() < 0.4f) { bot.money -= Weapons.NADE_PRICE[k]; bot.nades[k]++ }
        }
    }

    fun buyNade(k: Int) {
        if (!canBuy || k !in 0..2) return
        when {
            player.nades[k] >= Weapons.NADE_MAX[k] -> showMsg("En fazla ${Weapons.NADE_MAX[k]} ${Weapons.NADE_NAMES[k].lowercase(java.util.Locale("tr"))} taşıyabilirsin")
            player.money < Weapons.NADE_PRICE[k] -> showMsg("Paran yetmiyor")
            else -> { if (mode != FFA) player.money -= Weapons.NADE_PRICE[k]; player.nades[k]++; sounds.rackBack(1.3f) }
        }
    }

    /** i: silahın numarası (Weapon.id). */
    fun buy(i: Int) {
        if (!canBuy) return
        val w = Weapons.byId(i) ?: return
        if (w.slot == 2 || w.wild) return
        if (mode == PISTOL && w.slot != 0) { showMsg("Bu türde yalnız tabanca var"); return }
        if (w === player.side || player.primary === w) {
            player.slot = w.slot
            return
        }
        if (player.money < w.price) {
            showMsg("Paran yetmiyor")
            return
        }
        if (mode != FFA) player.money -= w.price
        player.give(w)
        sounds.rackBack(1f)
    }

    private fun endRound(winner: Int, why: String) {
        if (phase != LIVE) return
        if (nm == 1) net.send(Net.pack(Net.END) { it.writeByte(if (why.startsWith("Süre")) 1 else 0); it.writeByte(winner) })
        putAwayNade()
        lastWinner = winner
        if (winner == 1) { pScore++; tally.rounds++ }
        if (winner == 2) bScore++
        for (f in fighters) {
            val won = (winner == 1 && f.team == 0) || (winner == 2 && f.team == 1)
            f.money = min(f.money + if (won) 3000 else 1900, 16000)
            // Ölen silahını kaybeder
            if (!f.alive) { f.primary = null; f.sidearm = null; f.nades.fill(0) }
            f.vx = 0f
            f.vz = 0f
        }
        showMsg(why)
        matchOver = if (mode == BOMB) round >= ROUNDS else pScore >= WIN_ROUNDS || bScore >= WIN_ROUNDS
        canUse = 0
        useFrac = 0f
        taskT = 0f
        bomb.user = null
        phase = ROUND_END
        // Öldüreni gösteren kamera yarıda kesilmesin
        phaseT = max(4f, killT + 0.5f)
        announceT = 1.1f
        if (mode == BOMB && bomb.state >= Bomb.DEFUSED) { announceT = 2.8f; phaseT = max(phaseT, 5.5f) }
    }

    private fun showMsg(m: String) {
        message = m
        messageT = 3f
    }

    // ================= Güncelleme =================

    fun update(dtIn: Float) {
        hearNet()
        step(min(dtIn, 0.05f))
        tellNet(min(dtIn, 0.25f))
    }

    private fun step(dt: Float) {
        while (true) {
            val c = input.commands.poll() ?: break
            command(c)
        }
        if (loading > 0 && --loading == 0) { if (loadDiff >= 0) startMatch(loadDiff) else if (world.id != nextMap) { mapReady = false; world = World(nextMap); zoneRest() } }
        input.takeLook(look)
        if (paused && phase != MENU && nm == 0) {
            if (player.car != null) sounds.engine(false, false, 0f, 0f, 0f, 0f)
            sounds.fire(0f)
            pendX = 0f
            pendY = 0f
            return
        }
        // Parmak hareketi birkaç kareye yayılarak uygulanır: titreme süzülür, bakış akıcı olur
        pendX += look[0]
        pendY += look[1]
        val k = 1f - kotlin.math.exp(-dt * 30f)
        look[0] = pendX * k
        look[1] = pendY * k
        pendX -= look[0]
        pendY -= look[1]
        if (messageT > 0f) messageT -= dt
        if (hurtT > 0f) hurtT -= dt
        if (flashT > 0f) flashT -= dt
        if (hitMark > 0f) hitMark -= dt
        for (f in fighters) {
            if (f.flash > 0f) f.flash -= dt
            if (f.hitT > 0f) f.hitT -= dt
            if (f.limp > 0f) f.limp = max(0f, f.limp - dt / 4.5f)
            if (f.barrel > 0f) f.barrel -= dt * 0.28f
            if (f.seenT > 0f) f.seenT -= dt
        }
        for (f in feed) f.life -= dt
        feed.removeAll { it.life <= 0f }
        if (voiceT > 0f) voiceT -= dt
        if (missionT > 0f) {
            missionT -= dt
            if (missionT <= 0f) { sounds.mission(missionId); voiceT = 2f }
        }
        for (f in fighters) if (f.hurtSayT > 0f) f.hurtSayT -= dt
        if (announceT > 0f) {
            announceT -= dt
            if (announceT <= 0f && phase == ROUND_END) sounds.announce(lastWinner)
        }
        // Can azalınca kalp atışı duyulur, ekranın kenarındaki kan onunla kabarır
        if (beat > 0f) beat = max(0f, beat - dt * 2.6f)
        if (phase == LIVE && player.alive && player.hp < 35f) {
            beatT -= dt
            if (beatT <= 0f) { beatT = 0.62f + player.hp * 0.009f; beat = 1f; sounds.heart(0.95f - player.hp * 0.013f) }
        } else beatT = 0f
        shake = max(0f, shake - dt * 2.5f)
        viewRoll *= max(0f, 1f - dt * 7f)
        if (awardT > 0f) awardT -= dt
        if (killPopT > 0f) killPopT -= dt
        if (streakT > 0f) { streakT -= dt; if (streakT <= 0f) streak = 0 }
        updateDrops(dt)
        findDrop()
        if (mode == DROP && phase == LIVE && nm != 2) { houseT -= dt; if (houseT <= 0f) { houseT = 30f; stockHouses(false) } }
        indoorT -= dt
        if (indoorT <= 0f && phase != MENU) { indoorT = 0.3f; feelRoom() }
        painT -= dt
        missT -= dt
        lateSounds(dt)
        flyBullets(dt)
        measure(dt)
        fleshT -= dt
        updateEffects(dt)
        gunKick *= max(0f, 1f - dt * 12f)
        for (t in tracers) t.life -= dt
        tracers.removeAll { it.life <= 0f }
        for (i in impacts) i.life -= dt
        // Karlı bölgede nefes buharı: koşunca sıklaşır
        if (world.id == World.KARAYEL && phase != MENU) for (f in fighters) {
            if (!f.alive || f.air > 0 || f.car != null) continue
            f.vaporT -= dt * (if (f.speedNow > 3.4f) 2f else 1f)
            if (f.vaporT > 0f) continue
            f.vaporT = 2.6f + Random.nextFloat() * 0.8f
            if (earDist(f.x, f.z) < 14f && world.under(f.x, f.z, f.y) == 1) { val s = sin(f.yaw); val c = cos(f.yaw); fx.vapor(f.x + s * 0.32f, f.eyeY - 0.10f, f.z - c * 0.32f, s, -c) }
        }
        impacts.removeAll { it.life <= 0f }

        when (phase) {
            MENU -> {
                menuSpin += dt
                // Kamera yerinde hafifçe salınır, asker sağda durur: x, z, bakış; asker x, z, yön
                val m = MENU_VIEW[world.id]
                player.x = m[0] + sin(menuSpin * 0.31f) * 0.05f
                player.z = m[1] + cos(menuSpin * 0.23f) * 0.05f
                player.y = m[6] + sin(menuSpin * 0.47f) * 0.012f
                player.yaw = m[2] + sin(menuSpin * 0.19f) * 0.018f
                player.pitch = m[7] + sin(menuSpin * 0.27f) * 0.006f
                menuMan.x = m[3]
                menuMan.z = m[4]
                // Lobide asker ortada, sol tarafı kaplayan sayfalarda sağda durur
                menuK += ((if (menuMid) 1f else 0f) - menuK) * min(1f, dt * 5f)
                player.yaw += angDiff(atan2(m[3] - m[0], m[1] - m[4]), m[2]) * 0.96f * menuK
                menuMan.yaw = m[5] + menuTurn
                menuMan.emoteYaw = menuMan.yaw
                if (menuMan.emote >= 0) { menuMan.emoteT += dt; if (menuMan.emoteT >= MOVE_T[menuMan.emote]) menuMan.emote = -1 }
                return
            }
            BUY -> {
                phaseT -= dt
                if (taskT > 0f) taskT -= dt
                lookOnly()
                for (f in fighters) tickDraw(f, dt)
                if (phaseT <= 0f && nm != 2) goLive()
            }
            LIVE -> {
                phaseT -= dt
                if (taskT > 0f) taskT -= dt
                if (mode == BOMB) updateBomb(dt)
                if (ffa) updateSolo(dt)
                updatePlayer(dt)
                for (f in fighters) if (f.net) updateRemote(f, dt) else if (f.ai != null) botTick(f, dt)
                separate()
                if (nm == 2) { if (phaseT < 0f) phaseT = 0f }
                else if (phaseT <= 0f && phase == LIVE && mode == BOMB) timeUp()
                else if (phaseT <= 0f && phase == LIVE && ffa) endSolo(ranking()[0])
                else if (phaseT <= 0f && phase == LIVE) {
                    val a = teamHp(0)
                    val b = teamHp(1)
                    val w = when {
                        a > b -> 1
                        b > a -> 2
                        else -> 0
                    }
                    val us = if (teamSize == 1) "SEN" else "TAKIMIN"
                    endRound(w, "Süre doldu! " + when (w) { 1 -> "Canı fazla olan kazandı: $us"; 2 -> "Canı fazla olan kazandı: RAKİP"; else -> "Berabere" })
                }
            }
            ROUND_END -> {
                phaseT -= dt
                for (f in fighters) updateDeath(f, dt)
                lookOnly()
                if (phaseT <= 0f) { if (matchOver) { settle(true); phase = MATCH_END; phaseT = 0f } else if (nm != 2) startRound() }
            }
            MATCH_END -> for (f in fighters) updateDeath(f, dt)
        }
        updateSpec(dt)
        val s = spec
        smokeIn = if (clouds.isEmpty()) 0f else if (s != null) smokeAt(camX, camY, camZ) else smokeAt(player.x, player.eyeY, player.z)
        fx.inSmoke = smokeIn >= 0.97f
    }

    // ================= Ölüm kamerası ve izleme =================

    private fun updateSpec(dt: Float) {
        if (player.alive) {
            if (player.car != null) driveCam(dt)
            else if (player.air > 0 || player.landT > 0f) airCam(dt)
            else if (tpOut || tpK > 0f) tpCam(dt)
            else { spec = null; camR = 0f; camUp = 0f }
            return
        }
        camR = 0f
        val before = spec
        if (killT > 0f) killT -= dt
        val k = killer
        if (k != null && killT > 0f) spec = k
        else {
            val cur = specWant ?: before
            val mates = fighters.filter { it !== player && it.team == player.team && it.alive }
            // İzlenen düşerse bir an cesedi görünür, sonra sıradakine geçilir
            spec = when {
                cur != null && cur.team == player.team && cur !== player && (cur.alive || cur.deadT < 1f) -> cur
                mates.isNotEmpty() -> mates[0]
                else -> before
            }
            specWant = null
        }
        val f = spec ?: return
        val front = f === k && f.team != player.team
        // Öldüren önden (yüzü görünür), takım arkadaşı omzunun arkasından izlenir
        val want = if (front) f.yaw + PI.toFloat() + sin(killT * 0.8f) * 0.45f else f.yaw
        if (f !== before) specYaw = want else specYaw += angDiff(want, specYaw) * min(1f, dt * 5f)
        val sx = sin(specYaw)
        val sz = -cos(specYaw)
        val fy = if (f.alive) f.y + f.height - 0.2f else f.y + 0.4f
        val side = if (front) 0f else 0.4f
        val bx = -sx * 2.5f - sz * side
        val by = if (front) 0.25f else 0.45f
        val bz = -sz * 2.5f + sx * side
        val len = sqrt(bx * bx + by * by + bz * bz)
        world.raycast(f.x, fy, f.z, bx / len, by / len, bz / len, len + 0.25f, camHit)
        val d = max(0.02f, (if (camHit.hit) camHit.t else len + 0.25f) - 0.25f)
        // Sırtı duvardaysa kamera başına girer: o zaman bedeni çizilmez, gözünden bakılır
        specInside = d < 0.8f
        camX = f.x + bx / len * d
        camY = fy + by / len * d
        camZ = f.z + bz / len * d
        val ahead = if (front) 0f else 4f
        val tx = f.x + sx * ahead - camX
        val ty = fy - camY
        val tz = f.z + sz * ahead - camZ
        val tl = max(1e-3f, sqrt(tx * tx + ty * ty + tz * tz))
        camDX = tx / tl
        camDY = ty / tl
        camDZ = tz / tl
    }

    // ================= 3. şahıs görünümü (paraşüt türü) =================

    /** Oyuncunun seçimi: omuz arkası (varsayılan) ya da göz. */
    @Volatile var thirdPerson = true
    var running = false
        private set
    /** Koşunun hızlanması (0..1): yarım saniyede tam hıza çıkar. */
    private var rush = 0f
    /** Dürbün ekranı açık mı? Omuzdan göze inilmeden açılmaz. */
    val scoped get() = aiming && optic(player) >= 1 && tpK <= 0f
    /** Kamera omuzda mı? Nişan alınca göze iner, bırakınca omuza döner. */
    var tpOut = false
        private set
    /** Kameranın gözden omuza yolu (0..1). */
    var tpK = 0f
        private set
    /** Ekranın ortasının gösterdiği noktaya oyuncunun gözünden bakış: mermi buraya gider. */
    var tpYaw = 0f
        private set
    var tpPitch = 0f
        private set
    /** Kamera hedefi görüyor ama oyuncunun önünde engel var: merminin çarpacağı yer. */
    @Volatile var tpWall = false
    /** Ekranın ortasında rakip var ama arada duvar olduğu için vurulamaz. */
    val blocked get() = tpWall && tpFoe && player.air == 0
    private var tpFoe = false
    private val tpPiv = FloatArray(3)
    private val tpAt = FloatArray(3)
    private var tpEye = 0f
    private var tpD = 0f
    /** Geçiş boyunca ekranın ortasında kalan nokta. */
    private val tpLock = FloatArray(3)
    private var tpTurnY = 0f
    private var tpTurnP = 0f
    private var tpJX = 0f
    private var tpJY = 0f
    private var tpJZ = 0f

    /** Kameranın çevresinde döndüğü nokta: sağ omzun üstü. Tavan ve duvara girmez. */
    private fun shoulder(yaw: Float) {
        val p = player
        val rx = cos(yaw)
        val rz = sin(yaw)
        world.raycast(p.x, tpEye, p.z, 0f, 1f, 0f, TP_UP + 0.18f, camHit)
        val y = tpEye + max(0f, (if (camHit.hit) camHit.t else TP_UP + 0.18f) - 0.18f)
        // Eğilince kamera da o yana gider: sola eğilince sol omza geçer
        val k = p.peek
        val side = if (k >= 0f) TP_SIDE + 0.30f * k else TP_SIDE + (2f * TP_SIDE + 0.30f) * k
        val sg = if (side < 0f) -1f else 1f
        val reach = abs(side) + 0.2f
        world.raycast(p.x, y, p.z, rx * sg, 0f, rz * sg, reach, camHit)
        val r = max(0f, (if (camHit.hit) camHit.t else reach) - 0.2f) * sg
        tpPiv[0] = p.x + rx * r
        tpPiv[1] = y
        tpPiv[2] = p.z + rz * r
    }

    /** Işının ilk değdiği yer (duvar ya da rakip gövdesi) tpAt'e yazılır; mesafeyi döndürür. */
    private fun lookPoint(ox: Float, oy: Float, oz: Float, yaw: Float, pitch: Float): Float {
        val dx = sin(yaw) * cos(pitch)
        val dy = sin(pitch)
        val dz = -cos(yaw) * cos(pitch)
        val see = if (hava) 400f else 160f
        world.raycast(ox, oy, oz, dx, dy, dz, see, camHit)
        var t = if (camHit.hit) camHit.t else see
        val ground = !camHit.hit || camHit.ny > 0.5f
        tpFoe = false
        for (o in fighters) {
            if (o === player || o.team == player.team || !o.alive || o.air > 0) continue
            if (hitBody(o, ox, oy, oz, dx, dy, dz, t) > 0) { t = lastBodyT; tpFoe = true }
        }
        // Omuz ile göz arasındaki fark yüzünden derinlik önemli: rakibin yanındaki çimene bakılsa bile göz rakibin uzaklığına ayarlanır
        if (!tpFoe) {
            var best = 1f
            var depth = 0f
            for (o in fighters) {
                if (o === player || o.team == player.team || !o.alive || o.air > 0) continue
                val vx = o.x - ox
                val vy = o.y + o.height * 0.7f - oy
                val vz = o.z - oz
                val along = vx * dx + vy * dy + vz * dz
                if (along < 3f || along > see) continue
                val off = sqrt(max(0f, vx * vx + vy * vy + vz * vz - along * along)) / max(1.1f, along * 0.09f)
                if (off < best && world.clear(ox, oy, oz, o.x, o.y + o.height * 0.85f, o.z)) { best = off; depth = along }
            }
            // Yere sıyırarak bakınca değilen yer çok oynar: uzağa ayarlanır, nişan yerinden kaymaz
            t = if (depth > 0f) depth else if (ground) max(t, 60f) else t
        }
        t = max(t, 2.5f)
        tpAt[0] = ox + dx * t
        tpAt[1] = oy + dy * t
        tpAt[2] = oz + dz * t
        return t
    }

    private fun followEye(dt: Float) {
        // Basamakta kamera sıçramasın
        tpEye += (player.eyeY - tpEye) * min(1f, dt * 16f)
        tpEye = tpEye.coerceIn(player.eyeY - 0.45f, player.eyeY + 0.45f)
    }

    /** Her karede: ortadaki nişangâhın gösterdiği nokta ve oradan oyuncuya dönen atış yönü. */
    private fun tpSight() {
        val p = player
        tpWall = false
        if (!tpOut) { tpYaw = p.yaw; tpPitch = p.pitch; return }
        shoulder(p.yaw)
        lookPoint(tpPiv[0], tpPiv[1], tpPiv[2], p.yaw, p.pitch)
        val dx = tpAt[0] - p.eyeX
        val dy = tpAt[1] - p.eyeY
        val dz = tpAt[2] - p.eyeZ
        val h = sqrt(dx * dx + dz * dz)
        val l = max(0.01f, sqrt(h * h + dy * dy))
        tpYaw = atan2(dx, -dz)
        tpPitch = atan2(dy, max(h, 0.01f))
        world.raycast(p.eyeX, p.eyeY, p.eyeZ, dx / l, dy / l, dz / l, l, camHit)
        if (camHit.hit && camHit.t < l - 0.4f) {
            tpWall = true
        }
    }

    /** Göze inerken ve omuza çıkarken bakış öyle döner ki ekranın ortası aynı noktada kalır. */
    private fun tpSwitch() {
        // Kurma kolu çekilirken ya da şarjör değişirken kamera omuza çıkıp geri gelmez: nişan bırakılana kadar gözde kalır
        val out = (thirdPerson || player.emote >= 0) && hava && !input.aim
        if (out == tpOut) return
        val p = player
        val y0 = if (tpK > 0f) atan2(camDX, -camDZ) else p.yaw
        val p0 = if (tpK > 0f) kotlin.math.asin(camDY.coerceIn(-1f, 1f)) else p.pitch
        if (!out) {
            p.yaw += angDiff(tpYaw, p.yaw)
            p.pitch = tpPitch.coerceIn(-1.45f, 1.45f)
        } else {
            if (tpK <= 0f) tpEye = p.eyeY
            lookPoint(p.eyeX, p.eyeY, p.eyeZ, p.yaw, p.pitch)
            var yaw = p.yaw
            var pitch = p.pitch
            repeat(5) {
                shoulder(yaw)
                val dx = tpAt[0] - tpPiv[0]
                val dy = tpAt[1] - tpPiv[1]
                val dz = tpAt[2] - tpPiv[2]
                yaw = atan2(dx, -dz)
                pitch = atan2(dy, max(0.01f, sqrt(dx * dx + dz * dz)))
            }
            p.yaw += angDiff(yaw, p.yaw)
            p.pitch = pitch.coerceIn(-1.45f, 1.45f)
        }
        System.arraycopy(tpAt, 0, tpLock, 0, 3)
        tpOut = out
        // Bakış bu karede olduğu yerde kalır; kalan ufak fark süzülerek kapanır
        tpTurnY = 0f
        tpTurnP = 0f
        if (tpK > 0f) {
            tpAim(camX, camY, camZ)
            tpTurnY = angDiff(y0, tpDirY)
            tpTurnP = p0 - tpDirP
        }
        tpSight()
    }

    private var tpDirY = 0f
    private var tpDirP = 0f

    /** Bir yerden kilit noktasına bakış; oyuncunun geçiş sırasında parmağıyla çevirdiği kadarı eklenir. */
    private fun tpAim(x: Float, y: Float, z: Float) {
        val p = player
        val bx = if (tpOut) tpPiv[0] else p.eyeX
        val by = if (tpOut) tpPiv[1] else p.eyeY
        val bz = if (tpOut) tpPiv[2] else p.eyeZ
        val dx = tpLock[0] - x
        val dy = tpLock[1] - y
        val dz = tpLock[2] - z
        val ex = tpLock[0] - bx
        val ey = tpLock[1] - by
        val ez = tpLock[2] - bz
        tpDirY = p.yaw + angDiff(atan2(dx, -dz), atan2(ex, -ez))
        tpDirP = p.pitch + atan2(dy, max(0.01f, sqrt(dx * dx + dz * dz))) - atan2(ey, max(0.01f, sqrt(ex * ex + ez * ez)))
    }

    /** Yere inince ya da yeniden başlayınca: geçişsiz. */
    private fun tpReset() {
        tpOut = thirdPerson && hava
        tpK = if (tpOut) 1f else 0f
        tpEye = player.eyeY
        tpD = 0f
        tpTurnY = 0f
        tpTurnP = 0f
        tpJX = 0f
        tpJY = 0f
        tpJZ = 0f
        tpWall = false
        tpYaw = player.yaw
        tpPitch = player.pitch
    }

    private fun tpCam(dt: Float) {
        val p = player
        tpK = if (tpOut) min(1f, tpK + dt / 0.16f) else max(0f, tpK - dt / 0.13f)
        val settle = max(0f, 1f - dt * 13f)
        tpTurnY *= settle
        tpTurnP *= settle
        if (tpK <= 0f) { spec = null; tpD = 0f; tpTurnY = 0f; tpTurnP = 0f; return }
        spec = p
        followEye(dt)
        shoulder(p.yaw)
        // Kameranın arkaya uzandığı yön: geçişte omuzdan kilit noktasına bakış
        val moving = tpK < 1f
        if (moving) tpAim(tpPiv[0], tpPiv[1], tpPiv[2])
        val yaw = (if (moving) tpDirY else p.yaw) + tpTurnY
        val pitch = (if (moving) tpDirP else p.pitch) + tpTurnP
        val cp = cos(pitch)
        val dx = sin(yaw) * cp
        val dy = sin(pitch)
        val dz = -cos(yaw) * cp
        // Arkadaki duvar: ortadan ve iki yandan bakılır, kamera köşeye girmez
        var free = TP_BACK
        for (i in -1..1) {
            val ox = tpPiv[0] + cos(yaw) * 0.16f * i
            val oz = tpPiv[2] + sin(yaw) * 0.16f * i
            if (i != 0 && world.blocked(ox, oz, 0.02f, tpPiv[1] - 0.45f, tpPiv[1] + 0.02f)) continue
            world.raycast(ox, tpPiv[1], oz, -dx, -dy, -dz, TP_BACK + 0.25f, camHit)
            if (camHit.hit) free = min(free, max(0f, camHit.t - 0.25f))
        }
        val from = camR > 0f
        tpD = if (free < tpD || from) free else tpD + (free - tpD) * min(1f, dt * 7f)
        val k = tpK * tpK * (3f - 2f * tpK)
        var x = p.eyeX + (tpPiv[0] - dx * tpD - p.eyeX) * k
        var y = p.eyeY + (tpPiv[1] - dy * tpD - p.eyeY) * k
        var z = p.eyeZ + (tpPiv[2] - dz * tpD - p.eyeZ) * k
        // İniş kamerasından omuza süzülerek gelir
        if (from) { tpJX = camX - x; tpJY = camY - y; tpJZ = camZ - z; camR = 0f; camUp = 0f }
        val q = max(0f, 1f - dt * 6f)
        tpJX *= q
        tpJY *= q
        tpJZ *= q
        x += tpJX
        y = max(p.y.coerceAtMost(0f) + 0.3f, y + tpJY)
        z += tpJZ
        camX = x
        camY = y
        camZ = z
        camDX = dx
        camDY = dy
        camDZ = dz
        if (moving) {
            tpAim(x, y, z)
            val a = tpDirY + tpTurnY
            val b = tpDirP + tpTurnP
            camDX = sin(a) * cos(b)
            camDY = sin(b)
            camDZ = -cos(a) * cos(b)
        }
        // Kamera başının içindeyse gövde çizilmez
        val ex = x - p.x
        val ey = y - p.eyeY
        val ez = z - p.z
        specInside = ex * ex + ey * ey + ez * ez < 0.5f * 0.5f
    }

    private fun specStep(n: Int) {
        if (player.alive || killT > 0f && killer != null) return
        val mates = fighters.filter { it !== player && it.team == player.team && it.alive }
        if (mates.isEmpty()) return
        val i = mates.indexOf(spec)
        specWant = mates[if (i < 0) 0 else (i + n + mates.size) % mates.size]
    }

    // ================= Konuşmalar =================

    /** Oyuncu ve takım arkadaşları telsizden konuşur; üst üste binmesin diye aralıklı. */
    private fun say(f: Fighter, what: Int) {
        if (ffa && what != V_NADE) return
        if (f.team != player.team || !f.alive || voiceT > (if (what == V_KILL) 1.2f else 0f)) return
        voiceT = 2f
        sounds.say(what, 1f, f.voice)
    }

    /** Nişangâhın üstünde, görünen rakip var mı? */
    private fun updateAimName() {
        var name = ""
        for (f in fighters) {
            if (f.team == player.team || !f.alive || f.air > 0) continue
            val d = dist(player.x, player.z, f.x, f.z)
            if (d > 45f) continue
            val yaw = atan2(f.x - player.x, -(f.z - player.z))
            if (abs(angDiff(yaw, tpYaw)) * d > 0.45f) continue
            val y = player.eyeY + kotlin.math.tan(tpPitch) * d
            if (y < f.y - 0.1f || y > f.y + f.height + 0.15f) continue
            if (world.clear(player.eyeX, player.eyeY, player.eyeZ, f.eyeX, f.eyeY, f.eyeZ) && !smoked(player.eyeX, player.eyeY, player.eyeZ, f.x, f.eyeY, f.z)) { name = f.name; break }
        }
        aimName = name
    }

    private fun goLive() {
        phase = LIVE
        phaseT = roundTime
        buyOpen = false
        // Satın alma sırasında basılan nişan düğmesi rounda dürbün açık başlatmasın
        aiming = false
        input.aim = false
        for (f in fighters) { f.held = null; f.oldGun = null; f.drawT = -1f; f.cooldown = 0f }
        showMsg("BAŞLA!")
        fighters.filter { it !== player && it.team == player.team }.randomOrNull()?.let { say(it, V_GO) }
        if (mode == BOMB) taskT = 4f
        // Rakipler hep birden koşmaz: her biri kısa, farklı bir süre bekleyip ayrı yöne çıkar
        for (f in fighters) {
            val s = f.ai ?: continue
            botPickPatrol(f)
            s.holdT = if (mode == BOMB) (if (f === bomb.carrier) 2.5f + Random.nextFloat() * 2f else if (f.team == atkTeam) Random.nextFloat() * 1.6f else Random.nextFloat() * 0.5f)
                else if (f.team == player.team) Random.nextFloat() * 0.8f else 1f + Random.nextFloat() * 4f
            s.holdYaw = f.yaw
        }
    }

    private fun teamHp(t: Int) = fighters.filter { it.team == t }.sumOf { it.hp.toDouble() }.toFloat()
    private fun teamAlive(t: Int) = fighters.count { it.team == t && it.alive }
    fun aliveCount(t: Int) = teamAlive(t)

    /** Sahadakiler iç içe girmesin. */
    private fun separate() {
        for (i in fighters.indices) for (j in i + 1 until fighters.size) {
            val a = fighters[i]
            val b = fighters[j]
            if (abs(a.x - b.x) > 0.6f || abs(a.z - b.z) > 0.6f || a.car != null || b.car != null || abs(a.y - b.y) > 1.6f) continue
            if (!a.alive || !b.alive || a.air > 0 || b.air > 0) continue
            val dx = b.x - a.x
            val dz = b.z - a.z
            val d = sqrt(dx * dx + dz * dz)
            if (d < 0.55f && d > 1e-4f) {
                val push = (0.55f - d) * 0.5f
                val nx = dx / d * push
                val nz = dz / d * push
                nudge(a, -nx, -nz)
                nudge(b, nx, nz)
                // Karşı karşıya yürüyen iki kişi birbirini iterek kilitlenmesin: ikisi de sağından sıyrılır
                if (a.vx * b.vx + a.vz * b.vz < 0f) {
                    nudge(a, -dz / d * 0.03f, dx / d * 0.03f)
                    nudge(b, dz / d * 0.03f, -dx / d * 0.03f)
                } else {
                    // Yolda duran birinin arkasında takılan, onun yanından dolaşır
                    if (b.speedNow < 0.2f && a.vx * dx + a.vz * dz > 0f) { if (!nudge(a, -dz / d * 0.03f, dx / d * 0.03f)) nudge(a, dz / d * 0.03f, -dx / d * 0.03f) }
                    if (a.speedNow < 0.2f && b.vx * dx + b.vz * dz < 0f) { if (!nudge(b, dz / d * 0.03f, -dx / d * 0.03f)) nudge(b, -dz / d * 0.03f, dx / d * 0.03f) }
                }
            }
        }
    }

    private fun nudge(f: Fighter, dx: Float, dz: Float): Boolean {
        if (f === player || f.net || world.blocked(f.x + dx, f.z + dz, R, f.y, f.y + f.height)) return false
        f.x += dx
        f.z += dz
        return true
    }

    /** Menü düğmesi sesi. */
    fun uiClick() = sounds.click(0.7f)

    private fun command(c: Int) {
        when {
            c in Input.START_EASY..Input.START_HARD -> if (nm == 0 && net.role == Net.OFF) {
                val d = c - Input.START_EASY
                // Harita değişecekse önce yazı görünsün
                if (world.id != nextMap) { loading = 4; loadDiff = d } else if (loading == 0) startMatch(d)
            }
            c in Input.MODE until Input.MODE + MODES -> wantMode = c - Input.MODE
            c in Input.MAP until Input.MAP + World.COUNT -> wantMap = c - Input.MAP
            c in Input.TEAM..Input.TEAM + 3 -> teamSize = c - Input.TEAM + 1
            c == Input.TO_MENU -> { netQuit(); settle(matchOver); career?.last = null; phase = MENU; clearDrop(); player.air = 0; player.open = 0f; bomb.state = Bomb.NONE; for (m in marks) m.show = false; taskT = 0f; missionT = 0f; buyOpen = false; resetPlayerState(); player.hp = 100f; player.crouch = 0f }
            c == Input.SPEC_NEXT -> specStep(1)
            c == Input.SPEC_PREV -> specStep(-1)
            c == Input.READY -> { buyOpen = false; if (phase == BUY) { if (nm == 0) goLive() else ready() } }
            c in Input.BUY_NADE until Input.BUY -> buyNade(c - Input.BUY_NADE)
            c == Input.TAKE -> takeItem()
            c == Input.THROW || c == Input.THROW + 1 -> throwGun(c - Input.THROW)
            c in Input.SHED until Input.SHED + Hayatta.KINDS -> shedItem(c - Input.SHED)
            c == Input.CAR -> if (player.alive && phase == LIVE) { val a = player.car; if (a != null) { if (abs(a.speed) > 4f) { wantOut = !wantOut; if (wantOut) showMsg("Araç duruyor, inilecek") } else leaveCar() } else nearCar?.let { enterCar(it) } }
            c == Input.DOOR -> closeDoor()
            c in Input.EMOTE until Input.EMOTE + MOVE_T.size -> startMove(c - Input.EMOTE)
            c >= Input.OPTIC -> if (player.alive) setOptic((c - Input.OPTIC) / 10, (c - Input.OPTIC) % 10 - 1)
            c >= Input.BUY -> buy(c - Input.BUY)
            !player.alive || (phase != LIVE && phase != BUY) -> {}
            c == Input.MARK -> if (hava) setMark(input.markX, input.markZ)
            c == Input.UNMARK -> marks[4].show = false
            player.car != null -> {}
            player.air > 0 -> if (c == Input.LEAP || c == Input.JUMP) leap(player)
            player.landT > 0f -> {}
            c == Input.LEAP -> {}
            c in Input.HEAL..Input.HEAL + 2 -> { if (player.healT > 0f) stopHeal(player) else startHeal(player, c - Input.HEAL) }
            c == Input.CANCEL_NADE -> cancelNade()
            c == Input.PICK -> if (nearCrate) openCrate(player) else takeDrop()
            c == Input.RELOAD -> if (!nadeOut && player.healT <= 0f) startReload(player)
            c == Input.JUMP && player.onGround && phase == LIVE && !input.prone && player.prone < 0.1f && vault() -> {}
            c == Input.JUMP -> if (input.prone || player.prone > 0.1f) { input.prone = false; input.crouch = false } else if (player.onGround && phase == LIVE) { player.vy = 4.3f; player.onGround = false; player.hop = true }
            c == Input.SWAP -> { cancelNade(); swap(player) }
            c == Input.SLOT_PRIMARY -> { cancelNade(); select(player, 1) }
            c == Input.SLOT_PISTOL -> { cancelNade(); select(player, 0) }
            c == Input.SLOT_HANDS -> { cancelNade(); select(player, 3) }
            c == Input.SLOT_KNIFE -> if (!hava) { cancelNade(); if (player.slot != 2) select(player, 2) else select(player, if (player.primary != null) 1 else 0) }
            c == Input.FIRE_MODE -> if (player.weapon.auto) {
                player.singleMode = !player.singleMode
                sounds.click(0.8f)
            }
            c == Input.GRENADE -> nextNade()
        }
    }

    private fun swap(f: Fighter) = select(f, if (f.slot == 1) 0 else 1)

    /** Silah değiştirir: 0 yedek, 1 ana silah, 2 bıçak, 3 boş el. */
    private fun select(f: Fighter, n: Int) {
        if (f.slot == n || n == 1 && f.primary == null || n == 0 && f.strict && f.sidearm == null) return
        // Yarışta yalnız sıradaki silah ve bıçak vardır
        if (mode == RACE && n != 2 && n != Weapons.byId(LADDER[min(f.level, LADDER.size - 1)])!!.slot) return
        stopHeal(f)
        f.slot = n
        f.reloadT = 0f
        f.shellPend = false
        f.pumping = false
        f.cooldown = 0f
        if (f === player) {
            stabT = 0f
            aiming = false
            input.aim = false
        }
        tickDraw(f, 0f)
    }

    // ---- Dürbünler ----

    /** Oyuncunun silah türlerine taktığı dürbünler (paraşüt dışındaki türler; HudView kaydeder). */
    val myOptic = IntArray(25) { i -> Weapons.byId(i)?.let { Weapons.stockOptic(it) } ?: -1 }
    /** Paraşüt türünde çantadaki dürbün sayıları. */
    val optics = IntArray(6)
    var onOptic: (Int, Int) -> Unit = { _, _ -> }

    /** Silahın üstündeki dürbün; -1: yok. */
    fun optic(f: Fighter, s: Int = f.slot): Int {
        if (s > 1) return -1
        val w = (if (s == 1) f.primary else f.side) ?: return -1
        val k = if (hava && f !== menuMan) f.fit[s] else if (f === player) myOptic[w.id] else Weapons.stockOptic(w)
        return min(k, Weapons.maxOptic(w))
    }

    private fun setOptic(s: Int, k: Int) {
        val p = player
        val w = (if (s == 1) p.primary else p.side) ?: return
        if (s !in 0..1 || k > Weapons.maxOptic(w)) return
        if (hava) {
            if (k >= 0 && optics[k] <= 0) return
            if (p.fit[s] >= 0) optics[p.fit[s]]++
            if (k >= 0) optics[k]--
            p.fit[s] = k
        } else { myOptic[w.id] = k; onOptic(w.id, k) }
        aiming = false
        input.aim = false
        sounds.click(1f)
        sounds.magIn(1.5f, 0.6f)
        buzz(20, 90)
    }

    /** Nişandaki görüş açısı: 72 derecelik çıplak gözün tam 2, 3, 4, 6, 8 kat yakını. */
    fun aimFov(): Float {
        val k = optic(player)
        if (k >= 1) return (2.0 * Math.toDegrees(kotlin.math.atan(0.72654 / Weapons.ZOOM[k]))).toFloat()
        return if (player.weapon.scope) 55f else player.weapon.zoomFov
    }

    private fun drawLen(f: Fighter) = f.inT + if (f.rack) rackLen(f.weapon) else 0f

    private fun swapTimes(f: Fighter) { f.outT = if (hava) DROP_OUT else DRAW_OUT; f.inT = if (hava) DROP_IN else DRAW_IN }

    /** Eldeki silah değiştiyse (seçme, satın alma, yerden alma, yarışta basamak) değiştirme hareketini başlatır ve yürütür. */
    private fun tickDraw(f: Fighter, dt: Float) {
        val w = f.weapon
        val h = f.held
        if (h == null) { f.held = w; f.drawT = -1f; return }
        if (w !== h) {
            f.held = w
            // Yere bırakılan silah sırta gitmez, boş elle doğrudan yenisi alınır
            val kept = h === f.primary || h === f.side || h.slot == 2
            f.oldGun = if (kept) h else null
            swapTimes(f)
            f.drawT = if (kept) 0f else f.outT
            f.rack = w.slot < 2 && f.mag[f.slot] > 0 && !hava
            f.reloadT = 0f
            f.pumping = false
            f.shellPend = false
            f.cooldown = max(f.cooldown, drawLen(f) - f.drawT)
            if (f === player) aiming = false
        }
        if (f.drawT < 0f) return
        val a = f.drawT
        f.drawT += dt
        val b = f.drawT
        if (f.rack) {
            val v = mechVol(f)
            val l = rackLen(w)
            val ev = rackEv(w)
            val t0 = f.inT + ev[0] * l
            val t1 = f.inT + ev[1] * l
            if (v > 0f && a < t0 && b >= t0) { if (w.scope) sounds.boltOpen(v) else sounds.rackBack(1.08f, v) }
            if (v > 0f && a < t1 && b >= t1) { if (w.scope) sounds.boltClose(v) else sounds.slideForward(1.08f, v); if (f === player) buzz(16, 90) }
        }
        if (b >= drawLen(f)) { f.drawT = -1f; f.oldGun = null }
    }

    private fun lookOnly() {
        if (!player.alive) return
        applyLook()
    }

    private fun applyLook() {
        val sens = 0.0026f * lookSens * (if (aiming) aimSens * aimFov() / 72f else 1f)
        player.yaw += look[0] * sens
        val down = look[1] * sens
        if (down > 0f) recoilView = max(0f, recoilView - down)
        player.pitch = (player.pitch - down).coerceIn(-1.45f, 1.45f)
    }

    private fun updateDeath(f: Fighter, dt: Float) {
        if (!f.alive) f.deadT = min(1f, f.deadT + dt * 2f)
    }

    // ================= Bomba modu =================

    private fun startBomb() {
        bomb.state = Bomb.NONE
        bomb.carrier = null
        bomb.user = null
        bomb.planter = null
        bomb.seen = false
        useHint = ""
        for (m in marks) m.show = false
        if (mode != BOMB) return
        planSite = Random.nextInt(world.sites.size)
        // Bomba oyuncunun takımı kuracaksa oyuncudadır, yoksa rakiplerden birinde
        val c = if (attacking) player else fighters.filter { it.team == atkTeam }.random()
        bomb.carrier = c
        bomb.state = Bomb.CARRIED
        var k = Random.nextInt(2)
        for (f in fighters) if (f.team != atkTeam) f.ai?.site = k++ % 2
        for (i in 0..1) {
            val s = world.sites[i]
            marks[i].x = (s[0] + s[2]) / 2f
            marks[i].y = 2.4f
            marks[i].z = (s[1] + s[3]) / 2f
            marks[i].show = true
        }
        taskT = 6f
        voice(if (attacking) M_PLANT else M_DEFUSE, 0.7f)
    }

    /** Bomba anonsu, istenirse gecikmeli (patlama sesinin altında kaybolmasın). */
    private fun voice(id: Int, delay: Float) {
        missionId = id
        missionT = delay
    }

    fun siteAt(x: Float, z: Float): Int {
        for (i in world.sites.indices) {
            val s = world.sites[i]
            if (x > s[0] && z > s[1] && x < s[2] && z < s[3]) return i
        }
        return -1
    }

    /** Oyuncu kur/imha düğmesine basıyorsa ilerletir; o sırada yürüyemez ve ateş edemez. */
    private fun usePlayer(dt: Float): Boolean {
        val p = player
        val plant = bomb.state == Bomb.CARRIED && bomb.carrier === p && p.onGround && siteAt(p.x, p.z) >= 0
        val atBomb = bomb.state == Bomb.PLANTED && p.team != atkTeam && dist(p.x, p.z, bomb.x, bomb.z) < 1.6f && abs(p.y - bomb.y) < 1f
        // Bombayla aynı anda tek kişi uğraşır: arkadaşın başladıysa düğme çıkmaz
        val u = bomb.user
        val taken = u != null && u !== p && u.alive && (u.ai?.useT ?: bomb.useT) > 0f
        val defuse = atBomb && !taken
        useHint = if (taken && u!!.team == p.team && dist(p.x, p.z, u.x, u.z) < 4f) u.name + (if (bomb.state == Bomb.PLANTED) " bombayı imha ediyor" else " bombayı kuruyor") else ""
        canUse = if (plant) 1 else if (defuse) 2 else 0
        if (canUse == 0 || !input.use) {
            useT = 0f
            useFrac = 0f
            if (u === p) bomb.user = null
            return false
        }
        if (useT == 0f) { cancelNade(); sounds.click(0.9f) }
        bomb.user = p
        aiming = false
        input.aim = false
        triggerHeld = true
        val need = if (plant) PLANT_TIME else DEFUSE_TIME
        val before = useT
        useT += dt
        useSound(p, before, useT, plant)
        useFrac = min(1f, useT / need)
        input.prone = false
        p.proneWanted = false
        p.crouchWanted = true
        move(p, 0f, 0f, dt, 0f)
        tickWeapon(p, dt)
        if (useT >= need) {
            useT = 0f
            useFrac = 0f
            canUse = 0
            input.use = false
            bombDone(p, plant)
        }
        return true
    }

    /** Tuş bipi ve kopan kablonun sesi: el hareketiyle aynı anda, yakındakiler de duyar. */
    private fun useSound(f: Fighter, before: Float, now: Float, plant: Boolean) {
        bomb.useT = now
        val v = if (f === player) 0.6f else 0.6f * (1f - earDist(f.x, f.z) / 24f)
        if (v < 0.03f) return
        for (t in if (plant) PLANT_KEYS else DEFUSE_KEYS) if (before < t && now >= t) sounds.beep(v * 0.7f, if (plant && t == PLANT_KEYS.last()) 1.9f else 1.55f)
        if (!plant) for (t in WIRE_CUTS) if (before < t && now >= t) sounds.click(v * 1.5f)
    }

    private fun bombDone(f: Fighter, plant: Boolean) {
        if (nm == 2) net.send(Net.pack(Net.BOMB_REQ) { it.writeByte(if (plant) 1 else 2) }) else if (plant) plantBomb(f) else defuseBomb(f)
    }

    private fun plantBomb(f: Fighter) {
        // Önce kuran kazanır
        if (bomb.state != Bomb.CARRIED) return
        bomb.seen = f === player
        bomb.state = Bomb.PLANTED
        bomb.carrier = null
        bomb.user = null
        bomb.planter = f
        if (f === player) tally.bombs++
        // Boşsa ayağın altına değil, bir adım önüne konur
        val nx = f.x + sin(f.yaw) * 0.6f
        val nz = f.z - cos(f.yaw) * 0.6f
        val free = !world.blocked(nx, nz, 0.36f, f.y, f.y + 1.6f) && abs(world.groundAt(nx, nz, 0.2f, f.y) - f.y) < 0.05f
        bomb.x = if (free) nx else f.x
        bomb.z = if (free) nz else f.z
        bomb.y = world.groundAt(bomb.x, bomb.z, 0.2f, f.y)
        bomb.yaw = f.yaw
        bomb.site = max(0, siteAt(f.x, f.z))
        bomb.fuse = BOMB_FUSE
        bomb.settle = 1f
        bomb.beepT = 0f
        phaseT = BOMB_FUSE
        tellBomb(Bomb.PLANTED, f)
        f.money = min(f.money + 300, 16000)
        voice(if (attacking) M_GOAL else M_PLANTED, 0.15f)
        showMsg("Bomba kuruldu! " + if (attacking) "Patlayana kadar koru" else "Bul ve imha et!")
        retask()
    }

    private fun defuseBomb(f: Fighter) {
        if (bomb.state != Bomb.PLANTED) return
        bomb.state = Bomb.DEFUSED
        tellBomb(Bomb.DEFUSED, f)
        if (f === player) tally.bombs++
        bomb.user = null
        f.money = min(f.money + 300, 16000)
        voice(if (attacking) M_FAILED else M_DEFUSED, 0.15f)
        endRound(if (f.team == 0) 1 else 2, (if (f === player) "Bombayı imha ettin! " else "${f.name} bombayı imha etti! ") + if (f.team == 0) "Round sizin." else "Round rakibin.")
    }

    private fun dropBomb(f: Fighter) {
        bomb.state = Bomb.DROPPED
        bomb.carrier = null
        bomb.user = null
        bomb.x = f.x
        bomb.y = world.groundAt(f.x, f.z, 0.2f, f.y)
        bomb.z = f.z
        bomb.yaw = f.yaw
        tellBomb(Bomb.DROPPED, f)
        if (f.team == player.team && teamAlive(f.team) > 0) showMsg("Bomba yere düştü! Üstünden geçen alır")
        retask()
    }

    private fun takeBomb(f: Fighter) {
        bomb.state = Bomb.CARRIED
        bomb.carrier = f
        tellBomb(Bomb.CARRIED, f)
        if (f === player) { sounds.magIn(1.2f); showMsg("Bomba sende! A ya da B bölgesine kur") } else if (f.team == player.team) showMsg("${f.name} bombayı aldı")
        retask()
    }

    /** Durum değişti: çatışmada olmayan botlar görevlerini yeniden seçer. */
    private fun retask() {
        if (phase != LIVE) return
        for (f in fighters) {
            val s = f.ai ?: continue
            s.useT = 0f
            if (!f.alive || s.state == B_FIGHT) continue
            s.holdT = Random.nextFloat() * 0.4f
            botTask(f)
        }
    }

    private fun updateBomb(dt: Float) {
        val b = bomb
        val m = marks[2]
        when (b.state) {
            Bomb.CARRIED -> {
                val c = b.carrier
                if (c == null || !c.alive) { if (c != null && nm != 2) dropBomb(c) } else { b.x = c.x; b.y = c.y; b.z = c.z }
            }
            Bomb.DROPPED -> if (nm != 2) for (f in fighters) {
                if (f.team != atkTeam || !f.alive || dist(f.x, f.z, b.x, b.z) > 1.1f || abs(f.y - b.y) > 1.2f) continue
                takeBomb(f)
                break
            }
            Bomb.PLANTED -> {
                b.fuse -= dt
                b.blink -= dt
                b.settle = max(0f, b.settle - dt * 5f)
                // Yeri söylenmez: oyuncu bombayı kendi gözüyle görünce işaretlenir
                val p = player
                if (!b.seen && p.alive && dist(p.x, p.z, b.x, b.z) < 14f && (dist(p.x, p.z, b.x, b.z) < 2f || abs(angDiff(atan2(b.x - p.x, -(b.z - p.z)), p.yaw)) < 0.6f) &&
                    world.clear(p.x, p.eyeY, p.z, b.x, b.y + 0.35f, b.z)) b.seen = true
                b.beepT -= dt
                if (b.beepT <= 0f) {
                    // Süre azaldıkça bip sesi sıklaşır
                    b.beepT = (b.fuse / BOMB_FUSE * 0.95f + 0.09f).coerceAtLeast(0.11f)
                    b.blink = 0.09f
                    val v = 1f - earDist(b.x, b.z) / 45f
                    if (v > 0.03f) sounds.beep(v.coerceAtMost(1f), if (b.fuse < 10f) 1.12f else 1f)
                }
                if (b.fuse <= 0f && nm != 2) boom()
            }
        }
        // Simge bombanın üstünde değil, orada duran birinin başından yukarıda: arkasında kimse saklanmaz
        m.show = b.state == Bomb.PLANTED && b.seen && b.user !== player || b.state == Bomb.DROPPED && attacking
        m.x = b.x
        m.y = b.y + 2.15f
        for (i in 0..1) marks[i].show = b.state == Bomb.CARRIED || b.state == Bomb.DROPPED || b.state == Bomb.PLANTED && !b.seen
        m.z = b.z
        // Oyuncu bombayı hangi bölgeye götürüyorsa takım da oraya gider
        val c = b.carrier
        if (c != null && (c === player || c.net) && c.alive) {
            val near = world.sites.indices.minByOrNull { siteDist(it, c.x, c.z) } ?: 0
            if (near != planSite && siteDist(near, c.x, c.z) < 40f && siteDist(1 - near, c.x, c.z) - siteDist(near, c.x, c.z) > 8f) {
                planSite = near
                retask()
            }
        }
    }

    private fun siteDist(i: Int, x: Float, z: Float) = dist(x, z, (world.sites[i][0] + world.sites[i][2]) / 2f, (world.sites[i][1] + world.sites[i][3]) / 2f)

    private fun timeUp() {
        if (bomb.state == Bomb.PLANTED) { boom(); return }
        endRound(if (atkTeam == 0) 2 else 1, "Süre doldu, bomba kurulamadı! " + if (attacking) "Round rakibin." else "Round sizin.")
    }

    /** hit: ağdan gelen sonuç (kimin ne kadar canı kaldı); yoksa burada hesaplanır. */
    private fun boom(hit: List<Pair<Fighter, Float>>? = null) {
        val b = bomb
        if (b.state != Bomb.PLANTED) return
        b.state = Bomb.EXPLODED
        val gy = b.y
        sounds.explosion(1f)
        sounds.explosion(1f)
        shake = 1f
        blasts.add(Blast(b.x, gy + 0.6f, b.z))
        fx.explosion(b.x, gy + 0.5f, b.z, gy)
        for (i in 0 until 5) {
            val a = i * 1.257f + Random.nextFloat()
            fx.explosion(b.x + cos(a) * 2.3f, gy + 0.8f + (i % 3) * 0.9f, b.z + sin(a) * 2.3f, gy)
        }
        for (i in 0 until 6) { val a = i * 1.047f; scorches.add(Scorch(b.x + cos(a) * 1.3f, gy, b.z + sin(a) * 1.3f)) }
        val near = hit ?: fighters.filter { it.alive && dist(it.x, it.z, b.x, b.z) < BLAST_R }.map { f ->
            val fy = f.y + f.height * 0.6f
            // Duvar arkası korur, ama bombanın dibinde kurtuluş yok
            val open = world.clear(b.x, gy + 1.2f, b.z, f.x, fy, f.z)
            val r = dist(f.x, f.z, b.x, b.z)
            val dmg = 260f * (1f - r / BLAST_R) * (if (open) 1f else 0.35f)
            f to max(0f, f.hp - dmg)
        }
        if (nm == 1) net.send(Net.pack(Net.BOOM) { o -> o.writeByte(near.size); for ((f, h) in near) { o.writeByte(f.nid); o.writeFloat(h) } })
        for ((f, h) in near) {
            f.hp = h
            if (f.alive) { if (f === player) { hurtT = 0.6f; sounds.hurt() }; continue }
            f.deaths++
            feed.add(Feed("", atkTeam, "Bomba", f.name, f.team, 5, false))
            if (feed.size > 5) feed.removeAt(0)
            if (f === player) { killer = null; killT = 0f; putAwayNade(); aiming = false; input.fire = false; aimName = "" }
            layDown(f)
        }
        voice(M_BOOM, 1f)
        endRound(if (atkTeam == 0) 1 else 2, "Bomba patladı! " + if (attacking) "Round sizin." else "Round rakibin.")
    }

    /** Biri öldü: bomba kurulmadan kuran takım biterse savunan kazanır; kurulduysa round bombaya bağlıdır. */
    private fun bombDeath(f: Fighter, from: Fighter, head: Boolean) {
        if (phase != LIVE) return
        if (bomb.user === f) bomb.user = null
        f.ai?.useT = 0f
        val def = 1 - atkTeam
        val us = "Round sizin."
        val them = "Round rakibin."
        if (teamAlive(def) == 0) {
            endRound(if (atkTeam == 0) 1 else 2, (if (def == 1) "Rakip takım yok edildi! $us" else "Takımın yok edildi! $them"))
            return
        }
        if (teamAlive(atkTeam) == 0) {
            if (bomb.state == Bomb.PLANTED) {
                showMsg(if (attacking) "Takımın düştü ama bomba kurulu! Rakip imha edemezse round sizin" else "Rakipler bitti! Bomba patlamadan imha et")
                retask()
            } else endRound(if (def == 0) 1 else 2, (if (def == 0) "Rakip takım yok edildi! $us" else "Takımın yok edildi! $them"))
            return
        }
        if (bomb.carrier === f) { dropBomb(f); if (f.team == player.team) return }
        if (f === player) return
        if (f.team == 1) showMsg((if (from === player) (if (head) "${f.name} kafadan vuruldu! " else "${f.name} vuruldu! ") else "${f.name} düştü! ") + "Kalan rakip: ${teamAlive(1)}")
        else showMsg("${f.name} (takım arkadaşın) düştü! Kalan: ${teamAlive(0)}")
    }

    /** Bu botun bırakamayacağı bir işi var mı (sese ya da kaybettiği rakibin peşine gitmez)? */
    private fun busy(b: Fighter): Boolean {
        if (mode != BOMB) return false
        return bomb.carrier === b || bomb.state == Bomb.PLANTED && b.team != atkTeam || bomb.state == Bomb.DROPPED && b.team == atkTeam && nearestTo(b.team, bomb.x, bomb.z) === b
    }

    private fun nearestTo(team: Int, x: Float, z: Float): Fighter? {
        var best: Fighter? = null
        var bd = 1e9f
        for (f in fighters) {
            if (f.ai == null || f.team != team || !f.alive) continue
            val d = dist(f.x, f.z, x, z)
            if (d < bd) { bd = d; best = f }
        }
        return best
    }

    /** Merkeze [lo, hi] uzaklıkta, arkadaşlarının hedefinden ayrı bir yürüme noktası. */
    private fun spotNear(b: Fighter, x: Float, z: Float, lo: Float, hi: Float, see: Boolean): FloatArray? {
        var best: FloatArray? = null
        var bestS = -1e9f
        world.nodesIn(x, z, hi) { i ->
            val n = world.nodes[i]
            val d = dist(n[0], n[1], x, z)
            if (d < lo || d > hi) return@nodesIn
            var sc = Random.nextFloat() * 8f
            for (o in fighters) {
                val q = o.ai ?: continue
                if (o !== b && o.team == b.team && o.alive && dist(n[0], n[1], q.goalX, q.goalZ) < 4.5f) sc -= 9f
            }
            if (sc <= bestS) return@nodesIn
            if (see && !world.clear(n[0], 1.5f, n[1], x, 1.2f, z)) sc -= 6f
            if (sc > bestS) { bestS = sc; best = n }
        }
        return best
    }

    /** Botun bomba modundaki görevi. */
    private fun botTask(b: Fighter) {
        val s = b.ai ?: return
        s.state = B_PATROL
        val atk = b.team == atkTeam
        val st = if (atk) planSite else s.site
        val site = world.sites[if (bomb.state == Bomb.PLANTED) bomb.site else st]
        val cx = (site[0] + site[2]) / 2f
        val cz = (site[1] + site[3]) / 2f
        val g: FloatArray? = when {
            atk && bomb.state == Bomb.DROPPED && nearestTo(atkTeam, bomb.x, bomb.z) === b -> floatArrayOf(bomb.x, bomb.z)
            atk && bomb.carrier === b -> {
                // Bölgenin içinde boş bir nokta
                val inside = world.nodes.filter { it[0] > site[0] + 0.5f && it[1] > site[1] + 0.5f && it[0] < site[2] - 0.5f && it[1] < site[3] - 0.5f }
                if (inside.isEmpty()) floatArrayOf(cx, cz) else inside[Random.nextInt(inside.size)]
            }
            bomb.state == Bomb.PLANTED && !atk -> if (nearestTo(b.team, bomb.x, bomb.z) === b || dist(b.x, b.z, bomb.x, bomb.z) > 14f) floatArrayOf(bomb.x, bomb.z) else spotNear(b, bomb.x, bomb.z, 2.5f, 8f, true)
            bomb.state == Bomb.PLANTED -> spotNear(b, bomb.x, bomb.z, 4f, 13f, true)
            atk -> spotNear(b, cx, cz, 5f, 13f, false)
            // Savunan: çoğunlukla kendi bölgesi, arada bir ileriye bakar
            Random.nextFloat() < 0.22f -> spotNear(b, cx - 14f, cz + (48f - cz) * 0.4f, 0f, 12f, false)
            else -> spotNear(b, cx, cz, 2f, 13f, false)
        }
        if (g != null) botGoTo(b, g[0], g[1]) else botGoTo(b, cx, cz)
    }

    /** Bot bombayı kuruyor ya da imha ediyorsa true: o sırada yerinden kıpırdamaz. */
    private fun botUse(b: Fighter, dt: Float, sees: Boolean): Boolean {
        val s = b.ai ?: return false
        val plant = bomb.state == Bomb.CARRIED && bomb.carrier === b && b.onGround && siteAt(b.x, b.z) >= 0
        val defuse = bomb.state == Bomb.PLANTED && b.team != atkTeam && (bomb.user == null || bomb.user === b) && dist(b.x, b.z, bomb.x, bomb.z) < 1.2f
        val need = if (plant) PLANT_TIME else DEFUSE_TIME
        // Rakip görünürse bırakıp çatışır; bitmesine az kaldıysa ya da süre yetmeyecekse sürdürür
        val rush = need - s.useT < 1.4f || defuse && bomb.fuse < DEFUSE_TIME + 2.5f
        if (!plant && !defuse || (sees || s.state == B_FIGHT) && !rush) {
            if (bomb.user === b) bomb.user = null
            s.useT = 0f
            return false
        }
        // Bölgeye yeni girdiyse hemen kenarda değil, biraz içeride kurar
        if (plant && s.useT == 0f && s.path.size - s.pathI > 1 && Random.nextFloat() < 0.97f) return false
        bomb.user = b
        s.useT += dt
        useSound(b, s.useT - dt, s.useT, plant)
        s.stuckT = 0f
        b.crouchWanted = true
        if (s.useT >= need) {
            s.useT = 0f
            bombDone(b, plant)
        }
        return true
    }

    // ================= Oyuncu =================

    private fun updatePlayer(dt: Float) {
        val p = player
        if (!p.alive) {
            updateDeath(p, dt)
            return
        }
        applyLook()
        p.look = lookKit
        if (p.emote >= 0) moveTick(p, dt)
        if (p.car != null || p.air > 0 || p.landT > 0f || vaultT > 0f) { input.peek = 0; p.peek = 0f } else leanOut(p, dt)
        p.car?.let { aimName = ""; drive(p, it, dt); return }
        if (p.air > 0) { aimName = ""; airPlayer(dt); return }
        if (p.landT > 0f) { aimName = ""; landing(p, dt); return }
        if (vaultT > 0f) { aimName = ""; vaulting(p, dt); return }
        tpSight()
        updateAimName()
        if (mode == BOMB && usePlayer(dt)) return
        // Nişandan sonra yavaşça geri gelen tepme
        // Tepme yaydır: namlu bir anda ışınlanmaz, 50 milisaniyede kalkar; parmak aşağı çekerse geri dönüş ona sayılır
        val rise = 1f - kotlin.math.exp(-dt * 42f)
        val up = kickP * rise
        kickP -= up
        p.pitch = (p.pitch + up).coerceIn(-1.45f, 1.45f)
        recoilView += up * 0.62f
        val turn = kickY * rise
        kickY -= turn
        p.yaw += turn
        val rest = p.cooldown <= 0f
        val back = recoilView * (1f - kotlin.math.exp(-dt * (if (rest) 8.5f else 6f) / (0.8f + 0.12f * p.weapon.kick)))
        p.pitch -= back
        recoilView -= back

        // Üstü alçaksa doğrulamaz: masanın, aracın altında yatık ya da çömelik kalır
        if (p.prone > 0.5f && !input.prone && world.blocked(p.x, p.z, R - 0.02f, p.y + LOW_H, p.y + 1.28f)) { input.prone = true; showMsg("Burada kalkamazsın") }
        if (p.crouch > 0.5f && !input.crouch && !input.prone && world.blocked(p.x, p.z, R - 0.02f, p.y + 1.31f, p.y + 1.76f)) input.crouch = true
        // İlk yardım için dizlerinin üstüne kalkar, bitince kendiliğinden yeniden yatar
        p.proneWanted = input.prone && p.onGround && p.healT <= 0f
        if (p.takeT > 0f) taking(p, dt)
        p.crouchWanted = input.crouch || input.prone || p.prone > 0.05f || p.takeT > 0.12f
        if (nadeOut) input.aim = false
        // Kartal'da kurma kolu çekilirken dürbüne bakılmaz; basılıysa kurma bitince açılır
        if (p.melee) input.aim = false
        aiming = input.aim && p.reloadT <= 0f && p.drawT < 0f && !(p.pumping && p.weapon.scope)
        tpSwitch()
        // Çubuk az itilince yürür, sürüklenince koşar; ileri doğru koşu biraz daha hızlıdır
        running = input.run && !aiming && p.healT <= 0f && p.crouch < 0.5f
        val dash = running && -input.moveY > 0.35f && !input.fire && p.reloadT <= 0f
        rush = if (dash) min(1f, rush + dt / 0.5f) else max(0f, rush - dt / 0.2f)
        val pace = if (!input.run) (if (aiming || p.crouch > 0.5f) 0.75f else WALK) else 1f + ((if (hava) SPRINT_FAR else SPRINT) - 1f) * rush
        // Silahın ağırlığı tam koşuda daha az yavaşlatır
        // Yatarken nişan alan, ateş eden ya da bomba tutan yerinde durur
        val hold = p.prone > 0.4f && (aiming || input.fire && !p.melee || nadeOut || throwT > 0f)
        move(p, if (hold) 0f else input.moveX, if (hold) 0f else input.moveY, dt, (p.weapon.speed + (1f - p.weapon.speed) * 0.5f * rush) * pace * (if (aiming) 0.6f else 1f) * (if (p.healT > 0f) 0.5f else 1f) * (1f - 0.35f * abs(p.peek)))
        // Ayak sesi
        if (p.onGround && p.speedNow > 1f && p.crouch < 0.5f) {
            p.stepDist += p.speedNow * dt
            val fast = p.speedNow > 2.4f
            if (p.stepDist > (if (p.speedNow > 3.4f) 1.38f else if (fast) 1.06f else 0.9f)) {
                p.stepDist = 0f
                val on = world.under(p.x, p.z, p.y)
                sounds.step((if (fast) 0.32f else 0.13f) * (if (on == 0) 1f else 1.15f), on)
                if (fast) fx.kick(p.x, p.y, p.z, sin(p.yaw), -cos(p.yaw), on)
            }
        }
        crawlSound(p, dt)
        bob += p.speedNow * dt * (if (p.prone > 0.5f) 4.4f else if (p.speedNow > 3.4f) 2.28f else 2f)

        tickWeapon(p, dt)
        if (throwT > 0f) throwT -= dt
        if (nadeOut) { updateNade(dt); return }
        val w = p.weapon
        // Ateşe basmak sargıyı yarıda bırakır; o basış ateş etmez
        if (p.healT > 0f) { if (input.fire && !triggerHeld) stopHeal(p); triggerHeld = input.fire; input.aim = false; return }
        // Bomba iptal edilince basılı kalan parmak silahı ateşlemesin
        if (nadeFinger) { if (input.fire) { triggerHeld = true; return } else nadeFinger = false }
        if (p.melee) { updateKnife(p, dt); return }
        // Şarjör bitince silah kendiliğinden dolar (son atışın tepmesi bitince, tuşa basmadan)
        if (p.mag[p.slot] <= 0 && p.reloadT <= 0f && p.cooldown <= max(0f, w.interval - 0.25f)) startReload(p)
        if (input.fire) {
            if (p.mag[p.slot] <= 0 && p.reloadT <= 0f) {
                if (!triggerHeld) {
                    sounds.click(0.7f)
                    if (p.reserve[p.slot] > 0) startReload(p)
                }
            } else if (p.cooldown <= 0f && p.reloadT <= 0f && ((w.auto && !p.singleMode) || !triggerHeld)) {
                // Kare yavaş gelse bile ateş hızı düşmesin: bu karede birikmiş atışları yap
                var n = 0
                do {
                    shoot(p, true)
                    n++
                } while (w.auto && !p.singleMode && p.cooldown <= 0f && p.mag[p.slot] > 0 && n < 3)
            }
            triggerHeld = true
        } else {
            triggerHeld = false
        }
    }

    /** Bıçak ve yumruk: her basışta (basılı tutunca art arda) savurur; el öne geldiği anda önündeki rakibe değer. */
    private fun updateKnife(p: Fighter, dt: Float) {
        val fist = p.slot == 3
        if (stabT > 0f) {
            stabT -= dt
            if (!stabDone && stabT <= (if (fist) PUNCH - PUNCH_HIT else STAB - STAB_HIT)) { stabDone = true; stab(p) }
        }
        if (input.fire && p.cooldown <= 0f) {
            p.cooldown = p.weapon.interval
            stabT = if (fist) PUNCH else STAB
            stabDone = false
            punchRight = !punchRight
            if (fist) { p.punchT = PUNCH; p.punchR = punchRight; p.guardT = 2.4f }
            if (fist) sounds.punch(false) else sounds.knife(false)
        }
        triggerHeld = input.fire
    }

    private fun stab(p: Fighter) {
        p.protT = 0f
        val w = p.weapon
        val fist = p.slot == 3
        var best: Fighter? = null
        var bd = w.range
        for (f in fighters) {
            if (f.team == p.team || !f.alive || f.air > 0 || abs(f.y - p.y) > 1.3f) continue
            val d = dist(p.x, p.z, f.x, f.z)
            if (d >= bd || d > 0.7f && abs(angDiff(atan2(f.x - p.x, -(f.z - p.z)), p.yaw)) > 0.65f) continue
            if (!world.clear(p.x, p.eyeY - 0.2f, p.z, f.x, f.y + f.height * 0.65f, f.z)) continue
            bd = d
            best = f
        }
        val f = best
        if (f == null) {
            // Duvara ya da eşyaya çarptı
            val cp = cos(p.pitch)
            world.raycast(p.x, p.eyeY, p.z, sin(p.yaw) * cp, sin(p.pitch), -cos(p.yaw) * cp, 1.4f, rh)
            if (rh.hit && p === player) { if (fist) sounds.punch(true) else sounds.grenadeBounce(0.45f); if (fist) shake = max(shake, 0.25f) }
            return
        }
        if (p === player || earDist(p.x, p.z) < 12f) { if (fist) sounds.punch(true) else sounds.knife(true) }
        if (fist && p === player) { shake = max(shake, 0.3f); buzz(30, 150) }
        val dx = (f.x - p.x) / max(bd, 0.1f)
        val dz = (f.z - p.z) / max(bd, 0.1f)
        bleed(f.x - dx * 0.2f, f.y + f.height * 0.68f, f.z - dz * 0.2f, dx * 0.4f, 0.2f, dz * 0.4f, if (fist) 2 else 8)
        // Sırtı dönükse tek vuruş
        val back = abs(angDiff(atan2(dx, -dz), f.yaw)) < 1.05f
        damage(f, if (back && !fist) 200f else w.damage, p, false)
    }

    private fun tickWeapon(f: Fighter, dt: Float) {
        tickDraw(f, dt)
        if (f.fireT > 0f) f.fireT -= dt
        if (f.punchT > 0f) f.punchT -= dt
        if (f.guardT > 0f) f.guardT -= dt
        val cd0 = f.cooldown
        if (f.cooldown > 0f) f.cooldown -= dt
        if (f.pumping && f.reloadT <= 0f) {
            // Pompanın çekilip itilme sesi (çizimdeki hareketle aynı anda)
            val vol = mechVol(f)
            val near = vol > 0f
            if (f.weapon.scope) {
                // Kurma kolu: kaldır ve çek, it ve kilitle (süreler araclar/handpose.py ile aynı)
                val e0 = f.weapon.interval - cd0
                val e1 = f.weapon.interval - f.cooldown
                if (near && e0 < 0.42f && e1 >= 0.42f) sounds.boltOpen(vol)
                if (near && e0 < 0.79f && e1 >= 0.79f) sounds.boltClose(vol)
                if (e1 >= 1.12f) f.pumping = false
            } else {
                if (near && cd0 > 0.60f && f.cooldown <= 0.60f) sounds.rackBack(1.05f, vol)
                if (cd0 > 0.38f && f.cooldown <= 0.38f) { f.pumping = false; if (near) sounds.slideForward(1.05f, vol) }
            }
        }
        if (f.pumping && (f.reloadT > 0f || f.cooldown <= 0f)) f.pumping = false
        if (f.shellPend && f.cooldown <= (if (f.weapon.pellets > 1) 0.56f else 0.73f)) {
            f.shellPend = false
            eject(f)
        }
        f.spreadHeat = max(0f, f.spreadHeat - dt * 4.5f)
        // Uzun taramadan sonra ısınan namlu bir süre tüter
        if (f === player && f.barrel > 0.45f && f.cooldown <= 0f && gunDrawn && f.reloadT <= 0f) {
            f.fumeT -= dt
            if (f.fumeT <= 0f) { f.fumeT = 0.10f; fx.gunSmoke(muzzlePos[0], muzzlePos[1], muzzlePos[2], 0f, 0.35f, 0f, 0.42f + 0.3f * f.barrel) }
        }
        if (f.reloadT > 0f) {
            val w = f.weapon
            f.reloadT -= dt
            val frac = 1f - f.reloadT / w.reload
            val vol = mechVol(f)
            // Sesler çizimdeki el hareketiyle aynı anda: şarjör takılır, kurma kolu çekilir, bırakılır
            if (w.pellets > 1) {
                // Dört fişek tek tek, sonra pompa
                val at = SHELL_AT[min(f.reloadStage, SHELL_AT.size - 1)]
                if (f.reloadStage < SHELL_AT.size && frac > at) {
                    f.reloadStage++
                    if (vol > 0f) when (f.reloadStage) { 5 -> sounds.rackBack(1.05f, vol); 6 -> sounds.slideForward(1.05f, vol); else -> sounds.magIn(1.35f, vol) }
                }
            } else {
                val ev = reloadEv(w.like)
                val f0 = frac - dt / w.reload
                fun at(k: Int) = ev[k] > f0 && ev[k] <= frac
                if (vol > 0f) {
                    if (at(0)) sounds.magOut(1f, vol)
                    if (at(1)) { sounds.magIn(1f, vol); if (f === player) buzz(14, 70) }
                    if (at(2)) { if (w.scope) sounds.boltOpen(vol) else sounds.rackBack(1.1f, vol) }
                    if (at(3)) { if (w.scope) sounds.boltClose(vol) else sounds.slideForward(1.1f, vol); if (f === player) buzz(16, 90) }
                }
            }
            if (f.reloadT <= 0f) {
                f.reloadT = 0f
                val need = w.mag - f.mag[f.slot]
                val take = min(need, f.reserve[f.slot])
                f.mag[f.slot] += take
                // Takımsız türlerde yedek mermi bitmez
                if (mode == SURVIVE) { val c = Hayatta.cal(w); if (c >= 0) f.ammo[c] = max(0, f.ammo[c] - take); f.sync() }
                else if (!ffa) f.reserve[f.slot] -= take
            }
        }
    }

    private fun startReload(f: Fighter) {
        val w = f.weapon
        if (f.reloadT > 0f || f.drawT >= 0f || f.mag[f.slot] >= w.mag || f.reserve[f.slot] <= 0) return
        f.reloadT = w.reload
        f.reloadStage = 0
        // Omuz kamerasında şarjör dışarıdan izlenir: kamera göze inmez, nişandaysa omuza döner
        if (f === player) { aiming = false; if (thirdPerson && hava) input.aim = false }
    }

    /** Daire biçimli gövdeyi kutulara çarparak yürütür; masalara zıplanabilir. */
    private fun move(f: Fighter, mx: Float, my: Float, dt: Float, speedMul: Float) {
        val target = if (f.crouchWanted) 1f else 0f
        f.crouch += (target - f.crouch) * min(1f, dt * 10f)
        val fx = sin(f.yaw)
        val fz = -cos(f.yaw)
        val rx = cos(f.yaw)
        val rz = sin(f.yaw)
        var wx = rx * mx + fx * -my
        var wz = rz * mx + fz * -my
        val len = sqrt(wx * wx + wz * wz)
        if (len > 1f) { wx /= len; wz /= len }
        var spd = 4.3f * speedMul * (1f - 0.55f * f.crouch) * (1f - 0.28f * f.limp)
        lie(f, dt)
        // Sürünürken hız silaha bağlı değildir; yatıp kalkarken neredeyse durur
        if (f.prone > 0f) spd += (CRAWL * (1f - 0.28f * f.limp) * (if (f.prone > 0.95f) 1f else 0.5f) - spd) * min(1f, f.prone * 2.5f)
        val acc = if (f.onGround) 14f else 3f
        f.vx += (wx * spd - f.vx) * min(1f, acc * dt)
        f.vz += (wz * spd - f.vz) * min(1f, acc * dt)
        moveBody(f, dt)
        if (f.prone > 0.3f) legRoom(f, dt)
    }

    /** Yere yatış ve kalkış: ikisi de yarım saniyeden biraz uzun sürer. */
    private fun lie(f: Fighter, dt: Float) {
        f.prone = if (f.proneWanted) min(1f, f.prone + dt / 0.62f) else max(0f, f.prone - dt / 0.55f)
    }

    /** Yatanın bacakları duvara girmesin: arkası kapalıysa gövde öne kayar. */
    private fun legRoom(f: Fighter, dt: Float) {
        val bx = -sin(f.yaw)
        val bz = cos(f.yaw)
        val len = 1.3f * f.prone
        for (k in 1..3) {
            val d = len * k / 3f
            if (!world.blocked(f.x + bx * d, f.z + bz * d, 0.13f, f.y - 0.2f, f.y + 0.4f)) continue
            val s = min(dt * 2.6f, 0.08f)
            if (!world.blocked(f.x - bx * s, f.z - bz * s, R, f.y, f.y + f.height)) { f.x -= bx * s; f.z -= bz * s }
            return
        }
    }

    /** Üniformanın yere sürtünmesi: her çekişte bir. */
    private fun crawlSound(f: Fighter, dt: Float) {
        if (f.prone < 0.9f || f.speedNow < 0.3f) return
        f.stepDist += f.speedNow * dt
        if (f.stepDist < 0.40f) return
        f.stepDist = 0f
        val v = if (f === player) 0.5f else 0.4f * (1f - earDist(f.x, f.z) / 9f)
        if (v > 0.03f) sounds.crawl(v)
    }

    /** Basamakta gözün sıçramaması için: ayak bir anda yükselince göz arkadan yetişir. */
    var stepLag = 0f
    /** Pencerede eller dayanırken gözün hafifçe alçalması. */

    private fun moveBody(f: Fighter, dt: Float) {
        if (f === player) stepLag *= exp(-dt * 11f)
        val from = f.y
        val was = f.onGround
        val head = f.y + f.height
        val nx = f.x + f.vx * dt
        if (!world.blocked(nx, f.z, R, f.y, head)) f.x = nx else f.vx = 0f
        val nz = f.z + f.vz * dt
        if (!world.blocked(f.x, nz, R, f.y, head)) f.z = nz else f.vz = 0f
        if (world.isle) shore(f)
        // Yerçekimi ve basamak
        val g = world.groundAt(f.x, f.z, R * 0.9f, f.y)
        f.vy -= 13f * dt
        f.y += f.vy * dt
        // Eğimden ve alçak basamaktan inerken ayak yerden kesilmez
        if (f.y <= g || f.onGround && f.vy <= 0f && f.y - g < 0.22f) {
            if (!f.onGround && f.vy < -3f && f === player) sounds.step(0.4f)
            f.y = g
            f.vy = 0f
            if (f === player && was && abs(g - from) < 0.5f) stepLag = (stepLag + from - g).coerceIn(-0.4f, 0.4f)
            if (!f.onGround) clearEdge(f)
            f.onGround = true
            f.hop = false
        } else if (f.y - g > 0.05f) {
            f.onGround = false
        }
    }

    /** Çıkıntının tam kenarından inen gövde kenarın birkaç santim içinde kalabilir: en yakın boş yana ayrılır, takılıp kalmaz. */
    private fun clearEdge(f: Fighter) {
        val head = f.y + f.height
        if (!world.blocked(f.x, f.z, R, f.y, head)) return
        for (r in 1..5) for (i in 0 until 8) {
            val a = i * 0.7854f
            val x = f.x + sin(a) * r * 0.02f
            val z = f.z + cos(a) * r * 0.02f
            if (world.blocked(x, z, R + 0.003f, f.y, head)) continue
            f.x = x
            f.z = z
            return
        }
    }

    // ================= Atış =================

    private fun spreadDeg(f: Fighter): Float {
        val w = f.weapon
        val moveK = (f.speedNow / 4.3f).coerceIn(0f, 1f)
        var s = w.spread + w.moveSpread * moveK + f.spreadHeat * (if (w.auto) 0.35f else 0.6f)
        if (!f.onGround) s += 6f
        s *= (1f - 0.3f * f.crouch) * (1f - 0.35f * f.prone)
        // Nişanda mermi arpacığın gösterdiği yere gider (pompalının saçması yine dağılır)
        if (f === player && aiming) s *= if (w.scope) (if (optic(f) >= 0) 0.003f else 0.06f) else if (optic(f) >= 1) 0.05f else if (w.pellets > 1) 0.7f else 0.08f
        return s
    }

    private fun shoot(f: Fighter, isPlayer: Boolean) {
        val w = f.weapon
        f.protT = 0f
        f.mag[f.slot] = max(0, f.mag[f.slot] - 1)
        // Biriken zamanı koru (ateş hızı kare hızına bağlı kalmasın)
        f.cooldown = if (f.cooldown < 0f && f.cooldown > -w.interval) f.cooldown + w.interval else w.interval
        f.flash = 0.06f
        f.fireT = 1.4f
        f.flashRot = Random.nextFloat() * 6.28f
        f.barrel = min(1.3f, f.barrel + (if (w.auto) 0.075f else 0.2f))
        f.fumeT = 0.12f
        f.pumping = w.pellets > 1 || w.scope
        if (w.pellets > 1 || w.scope) f.shellPend = true else eject(f)
        muzzleSmoke(f)
        val spread = Math.toRadians(spreadDeg(f).toDouble()).toFloat()
        f.spreadHeat += 1f
        val ox = f.eyeX
        val oy = f.eyeY
        val oz = f.eyeZ
        val yaw = if (isPlayer) (if (tpOut) tpYaw else f.yaw) else if (ghost) ghostYaw else f.ai!!.aimYaw
        val pitch = if (isPlayer) (if (tpOut) tpPitch else f.pitch) else if (ghost) ghostPitch else f.ai!!.aimPitch
        var hitAny = false
        var head = false
        var other: Fighter? = null
        var totalDmg = 0f
        val show = isPlayer || mode != SURVIVE || earDist(f.x, f.z) < 75f
        for (k in 0 until w.pellets) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val r = if (ghost && w.pellets == 1) 0f else spread * sqrt(Random.nextFloat())
            val yy = yaw + cos(a) * r
            val pp = pitch + sin(a) * r
            if (nm != 0 && !ghost && k == 0) { val one = w.pellets == 1; tellShot(f, if (one) yy else yaw, if (one) pp else pitch) }
            var dx = sin(yy) * cos(pp)
            var dy = sin(pp)
            var dz = -cos(yy) * cos(pp)
            var maxT = 170f
            // Büyük haritalarda mermi kavis çizer: ilk parça hemen, kalanı uçarak (flyBullets)
            val far = hava && w.pellets == 1
            val v = Weapons.muzzle(w)
            val leg = LEG / v
            if (far) {
                val up = pp + Weapons.rise(w)
                dx = sin(yy) * cos(up); dz = -cos(yy) * cos(up)
                dy = sin(up) - Weapons.DROP_G * leg * leg * 0.5f / LEG
                val l = sqrt(dx * dx + dy * dy + dz * dz)
                dx /= l; dy /= l; dz /= l
                maxT = LEG * l
            }
            other = scan(f, ox, oy, oz, dx, dy, dz, maxT) ?: other
            val part = scanPart
            val struck = scanCar
            val glass = scanGlass
            val wallT = scanWall
            if (far && part == 0 && struck == null && !rh.hit) {
                val up = pp + Weapons.rise(w)
                bullets.add(Bullet(ox + dx * maxT, oy + dy * maxT, oz + dz * maxT, sin(yy) * cos(up) * v, sin(up) * v - Weapons.DROP_G * leg, -cos(yy) * cos(up) * v, f, w, ghost))
                if (bullets.size > 120) bullets.removeAt(0)
            }
            if (struck != null && part == 0) hitCar(struck, ox, oy, oz, dx, dy, dz, wallT, show, f, w, scanTyre)
            if (part > 0) {
                val t = lastBodyT
                var dmg = w.damage * when (part) { 3 -> w.headMul; 1 -> 0.75f; else -> 1f }
                if (glass != null && other?.car === glass) { hitCar(glass, ox, oy, oz, dx, dy, dz, max(0.5f, t - 0.7f), show, f, w, -1, 0.3f); if (part == 3) dmg = w.damage * 1.3f }
                if (w.pellets > 1) dmg *= (1.35f - t / 10f).coerceIn(0.2f, 1f)
                totalDmg += dmg
                hitAny = true
                hitPX = ox + dx * t
                hitPY = oy + dy * t
                hitPZ = oz + dz * t
                hitDX = dx
                hitDY = dy
                hitDZ = dz
                if (part == 3) head = true
                if (k == 0 && show) tracers.add(Tracer(ox + sin(yaw) * 0.6f, oy - 0.15f, oz - cos(yaw) * 0.6f, ox + dx * t, oy + dy * t, oz + dz * t))
            } else {
                if (rh.hit && show && struck == null) {
                    impacts.add(Impact(ox + dx * rh.t, oy + dy * rh.t, oz + dz * rh.t, rh.nx, rh.ny, rh.nz, dx, dy, dz, rh.t, rh.box.let { it != null && it.color == 0 && it.mat == Mat.PLAIN }, rh.box?.mat ?: 0f))
                    if (impacts.size > 90) impacts.removeAt(0)
                }
                if (show && (k == 0 || Random.nextFloat() < 0.3f)) {
                    tracers.add(Tracer(ox + sin(yaw) * 0.6f, oy - 0.15f, oz - cos(yaw) * 0.6f, ox + dx * wallT, oy + dy * wallT, oz + dz * wallT))
                }
            }
        }
        if (isPlayer) {
            sounds.weapon(w.sound, 1f, true)
            sounds.tail(w.sound, indoorK, 1f)
            // Açık havada atış karşı tepeden, binadan geri döner (taramada yalnız arada bir)
            if (indoorK < 0.5f && echoT <= 0f) { echoT = 0.45f; late.add(LateShot(if (mode == SURVIVE) 0.52f else 0.27f, w.sound, 0.34f, Random.nextFloat() - 0.5f, true)) }
            buzz((9f + w.kick * 7f).toInt(), (55f + w.kick * 42f).toInt())
            gunKick = 1f
            kickSide = Random.nextFloat() * 2f - 1f
            val kick = Math.toRadians(w.kick.toDouble()).toFloat() * (0.7f + Random.nextFloat() * 0.5f) * (if (aiming && w.scope) 0.5f else 1f) * (1f - 0.55f * player.prone) // yerde yatan silahı dirseğine dayar: yarıdan az seker
            kickP += kick
            // Taramada namlu hep aynı biçimde gezinir: önce bir yana, sonra öbür yana kayar
            kickY += (sin(player.spreadHeat * 0.75f + w.id * 1.7f) * 0.32f * min(1f, player.spreadHeat / 4f) + (Random.nextFloat() - 0.5f) * 0.35f) * kick
            // Kurarken dürbün kapanır; 3. şahısta kamera omuza fırlamasın diye nişan bırakılmaz, kurma bitince dürbün geri açılır
            if (w.scope) { aiming = false; if (!(thirdPerson && hava)) input.aim = false }
            // Silah sesi rakibe yerini belli eder
            botHear(player.x, player.z, player.team)
        } else {
            val hv = hearVol(f)
            if (hv > 0.015f) {
                // Ses saniyede 340 metre gider: uzaktaki silahın önce mermisi, sonra patlaması gelir
                val d = earDist(f.x, f.z)
                val pan = panOf(f.x, f.z)
                if (d > 20f && late.size < 24) late.add(LateShot(d / 340f, w.sound, hv, pan, false)) else sounds.weapon(w.sound, hv, false, pan)
                if (d > 45f && echoT <= 0f) { echoT = 0.4f; late.add(LateShot(d / 340f + 0.45f, w.sound, hv * 0.4f, -pan * 0.6f, true)) }
            }
            if (hv > 0.05f) sounds.tail(w.sound, indoorK, hv * 0.7f)
            if (f.team != player.team) f.seenT = 2f
            botHear(f.x, f.z, f.team)
        }
        if (!isPlayer && other !== player && f.team != player.team) nearMiss(ox, oy, oz, yaw, pitch, lastBodyT)
        val o = other
        if (hitAny && o != null) {
            if (show) bleed(hitPX, hitPY, hitPZ, hitDX, hitDY, hitDZ, if (head) 9 else 5)
            if (show) spatter(hitPX, hitPY, hitPZ, hitDX, hitDY, hitDZ, if (head || w.damage > 60f) 1.5f else 1f)
            damage(o, totalDmg, f, head, part = if (head) 3 else hitWhere)
        }
    }

    // Bir mermi parçasının değdiği ilk şey
    private var scanPart = 0
    private var scanCar: Arac? = null
    private var scanGlass: Arac? = null
    private var scanTyre = -1
    private var scanWall = 0f

    private fun scan(f: Fighter, ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, maxT: Float): Fighter? {
        world.raycast(ox, oy, oz, dx, dy, dz, maxT, rh)
        var wallT = if (rh.hit) rh.t else maxT
        // İçinde biri olan ya da yuvarlanan araç: saç mermiyi durdurur, camdan geçen mermi yavaşlar
        scanCar = null
        scanGlass = null
        scanTyre = -1
        if (mode == SURVIVE) {
            scanCar = if (rh.hit) rh.box?.car else null
            for (c in cars) {
                if (c.driver === f) continue
                // Işının yakınından geçmediği araçlar hemen elenir
                val cx = c.x - ox
                val cz = c.z - oz
                if (abs(cx * dz - cz * dx) > 3.3f || cx * dx + cz * dz < -3.5f || cx * dx + cz * dz > wallT + 3.5f) continue
                if (!c.parked) {
                    val q = c.ray(ox, oy, oz, dx, dy, dz)
                    if (q > 0f && q < wallT) { if (c.rayGlass && Random.nextFloat() < Arac.OPEN[c.kind]) scanGlass = c else { wallT = q; scanCar = c } }
                }
                if (c.wreck) continue
                // Teker çamurluğun hemen içinde kalabilir
                val q = c.tyreRay(ox, oy, oz, dx, dy, dz)
                if (q > 0f && q < wallT + (if (scanCar === c) 0.45f else 0f)) { wallT = min(wallT, q); scanCar = c; scanTyre = c.hitWheel }
            }
        }
        // Sadece karşı takım vurulur (takım arkadaşına mermi işlemez); en yakın gövde
        scanPart = 0
        var best: Fighter? = null
        var bestT = wallT
        for (o in fighters) {
            if (o.team == f.team || !o.alive || o.air > 0) continue
            val pp = hitBody(o, ox, oy, oz, dx, dy, dz, bestT)
            if (pp > 0) { scanPart = pp; bestT = lastBodyT; best = o; hitWhere = pp }
        }
        lastBodyT = bestT
        scanWall = wallT
        return best
    }

    /** Uçan mermi: ilk 60 metreden sonrasını kendi hızıyla, yere doğru eğilerek alır. */
    private class Bullet(var x: Float, var y: Float, var z: Float, var vx: Float, var vy: Float, var vz: Float, val f: Fighter, val w: Weapon, val ghost: Boolean) { var gone = LEG }
    private val bullets = ArrayList<Bullet>()
    /** Deneme için: havadaki mermi sayısı. */
    val flying get() = bullets.size

    private fun flyBullets(dt: Float) {
        var i = 0
        while (i < bullets.size) if (fly(bullets[i], dt)) bullets.removeAt(i) else i++
    }

    /** Bir karelik yol; mermi bir şeye çarptıysa ya da çok uzaklaştıysa true. */
    private fun fly(b: Bullet, dt: Float): Boolean {
        val f = b.f
        val w = b.w
        val mx = b.vx * dt
        val my = b.vy * dt - Weapons.DROP_G * dt * dt * 0.5f
        val mz = b.vz * dt
        b.vy -= Weapons.DROP_G * dt
        val l = sqrt(mx * mx + my * my + mz * mz)
        if (l < 1e-4f) return false
        if (b.x < 0f || b.z < 0f || b.x >= world.W || b.z >= world.D || b.y < -3f) return true
        val dx = mx / l
        val dy = my / l
        val dz = mz / l
        val ox = b.x
        val oy = b.y
        val oz = b.z
        val o = scan(f, ox, oy, oz, dx, dy, dz, l)
        val part = scanPart
        val end = if (part > 0) lastBodyT else scanWall
        val show = f === player || earDist(ox, oz) < 90f
        if (show) tracers.add(Tracer(ox, oy, oz, ox + dx * end, oy + dy * end, oz + dz * end))
        if (f !== player && f.team != player.team && o !== player) nearMiss(ox, oy, oz, atan2(dx, -dz), kotlin.math.asin(dy.coerceIn(-1f, 1f)), end)
        val car = scanCar
        if (part > 0 && o != null) {
            val glass = scanGlass
            var dmg = w.damage * when (part) { 3 -> w.headMul; 1 -> 0.75f; else -> 1f }
            if (glass != null && o.car === glass) { hitCar(glass, ox, oy, oz, dx, dy, dz, max(0f, end - 0.7f), show, f, w, -1, 0.3f); if (part == 3) dmg = w.damage * 1.3f }
            hitPX = ox + dx * end; hitPY = oy + dy * end; hitPZ = oz + dz * end
            hitDX = dx; hitDY = dy; hitDZ = dz
            hitWhere = part
            val head = part == 3
            if (show) { bleed(hitPX, hitPY, hitPZ, dx, dy, dz, if (head) 9 else 5); spatter(hitPX, hitPY, hitPZ, dx, dy, dz, if (head || w.damage > 60f) 1.5f else 1f) }
            val g = ghost
            ghost = b.ghost
            damage(o, dmg, f, head, part = part)
            ghost = g
            return true
        }
        if (car != null) { hitCar(car, ox, oy, oz, dx, dy, dz, end, show, f, w, scanTyre); return true }
        if (rh.hit) {
            if (show) {
                impacts.add(Impact(ox + dx * end, oy + dy * end, oz + dz * end, rh.nx, rh.ny, rh.nz, dx, dy, dz, rh.t, rh.box.let { it != null && it.color == 0 && it.mat == Mat.PLAIN }, rh.box?.mat ?: 0f))
                if (impacts.size > 90) impacts.removeAt(0)
            }
            return true
        }
        b.x = ox + mx
        b.y = oy + my
        b.z = oz + mz
        b.gone += l
        return b.gone > BULLET_FAR
    }

    /** Dürbünün ortasındaki şeyin uzaklığı (metre); çok uzaksa -1. */
    @Volatile var ranged = -1
        private set
    private var rangeT = 0f

    private fun measure(dt: Float) {
        rangeT -= dt
        if (rangeT > 0f) return
        rangeT = 0.1f
        if (!hava || !scoped || !player.alive) { ranged = -1; return }
        val p = player
        val dx = sin(p.yaw) * cos(p.pitch)
        val dy = sin(p.pitch)
        val dz = -cos(p.yaw) * cos(p.pitch)
        world.raycast(p.eyeX, p.eyeY, p.eyeZ, dx, dy, dz, 600f, camHit)
        var t = if (camHit.hit) camHit.t else 600f
        for (o in fighters) if (o !== p && o.alive && o.air == 0 && hitBody(o, p.eyeX, p.eyeY, p.eyeZ, dx, dy, dz, t) > 0) t = lastBodyT
        ranged = if (t < 599f) t.toInt() else -1
    }

    // ================= Köşeden eğilme =================

    /** Baş yana uzanır; yanı duvarsa ancak sığdığı kadar. Koşunca, zıplayınca, yatınca kendiliğinden doğrulur. */
    private fun leanOut(p: Fighter, dt: Float) {
        if (input.peek != 0 && (running && p.speedNow > 2.6f || !p.onGround || input.prone || p.prone > 0.05f || p.takeT > 0f)) input.peek = 0
        p.peekWant = if (p.healT > 0f) 0f else input.peek.toFloat()
        peekTo(p, dt)
    }

    private fun peekTo(f: Fighter, dt: Float) {
        if (f.peek == 0f && f.peekWant == 0f) return
        var want = f.peekWant
        val s = if (want != 0f) want else f.peek
        val side = if (s > 0f) 1f else -1f
        val off = PEEK * (1f - 0.22f * f.crouch)
        world.raycast(f.x, f.y + f.height - 0.12f, f.z, cos(f.yaw) * side, 0f, sin(f.yaw) * side, off + 0.17f, camHit)
        val room = if (camHit.hit) ((camHit.t - 0.17f) / off).coerceIn(0f, 1f) else 1f
        want = want.coerceIn(-room, room)
        f.peek += (want - f.peek) * (1f - exp(-dt * 13f))
        if (f.peek * side > room) f.peek = room * side
        if (want == 0f && abs(f.peek) < 0.01f) f.peek = 0f
    }

    /** Mermi araca çarptı: kıvılcım, saçta tok ses ve delik, içindeki sarsılır; sağlığı düşer, lastiği patlar. */
    private fun hitCar(c: Arac, ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, t: Float, show: Boolean, by: Fighter, w: Weapon, wheel: Int, k: Float = 1f) {
        if (show) {
            val kind = if (wheel >= 0) 0 else 1
            fx.chip(ox + dx * t, oy + dy * t, oz + dz * t, -dx, 0.35f - dy, -dz, kind)
            if (wheel < 0) {
                fx.chip(ox + dx * t, oy + dy * t, oz + dz * t, -dx + dz * 0.6f, 0.7f, -dz - dx * 0.6f, 1)
                if (!c.moto && !c.wreck) {
                    impacts.add(Impact(ox + dx * t, oy + dy * t, oz + dz * t, -dx, -dy, -dz, dx, dy, dz, t, true, Mat.PLAIN).also { it.car = c })
                    if (impacts.size > 90) impacts.removeAt(0)
                }
            }
        }
        val v = 1f - earDist(c.x, c.z) / 40f
        if (v > 0.04f && carHitT <= 0f) { carHitT = 0.07f; sounds.carHit(if (c.driver === player) 0.9f else v * v * 0.7f) }
        if (c.driver === player) { shake = max(shake, 0.14f); buzz(20, 90) }
        if (c.wreck) return
        if (by === player) { shotCar = c; shotCarT = 2.6f; if (hitMark <= 0f) { hitMark = 0.16f; hitKill = false; hitHead = false } }
        // Botlar arabayı daha geç bitirir: kaçmaya zaman kalır
        val d = w.damage * k * (if (w.scope) 1.6f else 1f) * (if (by.ai != null) 0.6f else 1f)
        if (wheel >= 0) {
            if (c.hitTyre(wheel, d)) burst(c, wheel)
            harm(c, d * 0.12f, by)
        } else harm(c, d, by)
    }

    /** Oyuncunun az önce vurduğu araç: sağlığı ekranda kısa süre görünür. */
    @Volatile var shotCar: Arac? = null
    @Volatile var shotCarT = 0f
    val shards = ArrayList<Shard>()

    /** Lastik patladı. */
    private fun burst(c: Arac, i: Int) {
        val x = c.x + c.fx * c.ahead(i) - c.fz * c.aside(i)
        val z = c.z + c.fz * c.ahead(i) + c.fx * c.aside(i)
        val v = 1f - earDist(x, z) / 70f
        if (v > 0.03f) sounds.tyre(v * v)
        if (v > 0f) fx.tyrePop(x, c.y + 0.25f, z, -c.fz * (if (c.aside(i) < 0f) -1f else 1f), c.fx * (if (c.aside(i) < 0f) -1f else 1f))
        c.rollV += if (c.aside(i) < 0f) 0.9f else -0.9f
        if (c.driver === player) { shake = max(shake, 0.4f); buzz(120, 200); showMsg("LASTİK PATLADI!") }
    }

    /** Aracın sağlığını düşürür; biterse patlar. */
    private fun harm(c: Arac, d: Float, by: Fighter?) {
        if (c.wreck || d <= 0f) return
        val was = c.health
        c.hp -= d
        if (by != null) c.lastBy = by
        if (c.hp <= 0f) { blow(c); return }
        if (was >= Arac.BURN && c.health < Arac.BURN) {
            val v = 1f - earDist(c.x, c.z) / 60f
            if (v > 0.03f) sounds.ignite(v * v)
            if (c.driver === player) { showMsg("ARAÇ YANIYOR! HEMEN İN!"); sounds.beep(0.8f, 1.2f); buzz(200, 220) }
        }
    }

    /** Araç patlar: alev topu, fırlayan tekerler; içindeki ölür, yakındakiler ve yakındaki araçlar hasar alır. */
    private fun blow(c: Arac) {
        c.wreck = true
        c.hp = 0f
        c.burnT = 24f + Random.nextFloat() * 8f
        c.park(world, false)
        c.vy = if (c.moto) 5f else 4.2f
        c.rollV = (if (Random.nextBoolean()) 1f else -1f) * 3.4f
        c.tiltV = 2.5f
        c.vx *= 0.5f
        c.vz *= 0.5f
        val cy = c.y + 0.7f
        blasts.add(Blast(c.x, cy, c.z))
        val d = earDist(c.x, c.z)
        if (d < 260f) sounds.carBlast((1.05f - d / 240f).coerceIn(0.08f, 1f))
        shake = max(shake, (1.1f - d / 26f).coerceIn(0f, 1f))
        fx.explosion(c.x, cy, c.z, c.y)
        fx.carBlast(c.x, cy, c.z, c.y)
        for (i in -1..1) scorches.add(Scorch(c.x + c.fx * i * c.len * 0.3f, c.y, c.z + c.fz * i * c.len * 0.3f))
        impacts.removeAll { it.car === c }
        for (i in 0..3) {
            c.tyre[i] = 0f
            if (c.moto && i % 2 == 1 || Random.nextFloat() < 0.45f && !(i == 3 && c.lost == 0)) continue
            c.lost = c.lost or (1 shl i)
            val sx = -c.fz * (if (c.aside(i) < 0f) -1f else 1f)
            val sz = c.fx * (if (c.aside(i) < 0f) -1f else 1f)
            val s = 3f + Random.nextFloat() * 4f
            shards.add(Shard(c.kind, i, c.x + c.fx * c.ahead(i) - c.fz * c.aside(i), c.y + 0.5f, c.z + c.fz * c.ahead(i) + c.fx * c.aside(i), sx * s + c.vx + (Random.nextFloat() - 0.5f) * 3f, 5f + Random.nextFloat() * 5f, sz * s + c.vz + (Random.nextFloat() - 0.5f) * 3f, c.rad(i)))
        }
        while (shards.size > 14) shards.removeAt(0)
        val by = c.lastBy
        val drv = c.driver
        if (drv != null) {
            blown(drv, 500f, by ?: drv, c)
            // Dokunulmazken patladıysa dışarı atılır
            if (c.driver != null) { if (drv === player) leaveCar() else { drv.car = null; c.driver = null } }
        }
        if (phase == LIVE) {
            botHear(c.x, c.z, -1)
            for (f in fighters.toList()) {
                if (!f.alive || f.air > 0 || f === drv || phase != LIVE) continue
                val fy = f.y + f.height * 0.5f
                val dy = fy - cy
                val r = sqrt(max(0f, c.gap(f.x, f.z)).let { it * it } + dy * dy)
                if (r > BLOW_R) continue
                var dmg = 170f * (1f - r / BLOW_R).let { it * it * 0.5f + it * 0.5f }
                if (!world.clear(c.x, cy + 0.4f, c.z, f.x, fy, f.z) && !world.clear(c.x, cy + 0.4f, c.z, f.x, f.y + f.height - 0.1f, f.z)) dmg *= 0.2f
                if (dmg < 1f) continue
                if (f === player) { shake = 1f; buzz(260, 255) } else if (earDist(f.x, f.z) < 60f) bleed(f.x, fy, f.z, 0f, 0.4f, 0f, 8)
                blown(f, dmg, by ?: f, c)
            }
        }
        for (o in cars) if (o !== c && !o.wreck && dist(o.x, o.z, c.x, c.z) < 11f) shock(o, c.x, c.z, 0.6f, BLOW_R, by)
    }

    /** Patlamanın yakındaki araca etkisi: k en çok ne kadar sağlık götüreceği. */
    private fun shock(o: Arac, x: Float, z: Float, k: Float, r: Float, by: Fighter?) {
        val q = 1f - o.gap(x, z) / r
        if (q <= 0f || o.wreck) return
        for (i in 0..3) if (!(o.moto && i % 2 == 1) && dist(o.x + o.fx * o.ahead(i) - o.fz * o.aside(i), o.z + o.fz * o.ahead(i) + o.fx * o.aside(i), x, z) < 2.4f && o.hitTyre(i, 999f)) burst(o, i)
        harm(o, o.tough * k * q, by)
    }

    private fun blown(f: Fighter, dmg: Float, from: Fighter, c: Arac) {
        byCar = true
        byBlast = true
        damage(f, dmg, from, false, true, f.x - c.x + 0.01f, f.z - c.z)
        byCar = false
        byBlast = false
    }
    private var byBlast = false
    private var fireHurt = 0f

    /** Hasarlı araçlar tüter, yanar, sonunda patlar; enkaz bir süre daha yanar. */
    private fun tickCars(dt: Float) {
        if (shotCarT > 0f) shotCarT -= dt
        if (fireHurt > 0f) fireHurt -= dt
        var loud = 0f
        for (n in cars.indices) {
            val c = cars[n]
            c.deflate(dt)
            if (!c.wreck && c.health >= Arac.SMOKE) continue
            val d = earDist(c.x, c.z)
            if (!c.wreck && c.health < Arac.BURN) {
                harm(c, c.tough * 0.034f * dt, null)
                if (!c.wreck) loud = max(loud, (1f - d / 30f) * 0.7f)
            } else if (c.wreck) {
                c.deadT += dt
                if (c.burnT > 0f) {
                    c.burnT -= dt
                    loud = max(loud, (1f - d / 34f) * min(1f, c.burnT / 6f))
                    // Alevin dibinde duran yanar
                    val p = player
                    if (c.deadT > 1.5f && fireHurt <= 0f && p.alive && p.air == 0 && p.car == null && abs(p.y - c.y) < 2.6f && c.gap(p.x, p.z) < 0.75f) { fireHurt = 0.6f; blown(p, 5f, c.lastBy ?: p, c) }
                }
            }
            if (d > 150f) continue
            // Duman ve alev: uzakta daha seyrek
            c.fxT -= dt
            if (c.fxT > 0f) continue
            val hood = if (c.moto) 0.1f else if (c.kind == 5) -c.len * 0.32f else c.len * 0.34f
            val top = c.y + (if (c.moto) 0.6f else Arac.BODY[c.kind] - 0.05f)
            if (c.wreck) {
                val k = (c.burnT / 10f).coerceIn(0f, 1f)
                if (c.burnT <= 0f && c.deadT > 75f) continue
                c.fxT = (if (k > 0f) 0.07f else 0.35f) * (if (d > 60f) 2f else 1f)
                val a = (Random.nextFloat() - 0.5f) * c.len * 0.75f
                val b = if (c.moto) -0.2f - Random.nextFloat() * 0.55f else (Random.nextFloat() - 0.5f) * c.half * 1.3f
                fx.carFire(c.x + c.fx * a - c.fz * b, if (c.moto) c.y + 0.2f else top - 0.15f, c.z + c.fz * a + c.fx * b, k, 1f, c.moto)
            } else {
                val fire = c.health < Arac.BURN
                c.fxT = (if (fire) 0.085f else 0.16f) * (if (d > 60f) 2f else 1f)
                val b = (Random.nextFloat() - 0.5f) * c.half
                fx.carFire(c.x + c.fx * hood - c.fz * b, top, c.z + c.fz * hood + c.fx * b, if (fire) 0.45f + 0.4f * (1f - c.health / Arac.BURN) else 0f, ((Arac.SMOKE - c.health) / (Arac.SMOKE - Arac.BURN)).coerceIn(0f, 1f), c.moto)
            }
        }
        sounds.fire(loud.coerceIn(0f, 1f))
        var i = 0
        while (i < shards.size) {
            val s = shards[i]
            s.life -= dt
            if (s.life <= 0f) { shards.removeAt(i); continue }
            i++
            val v = sqrt(s.vx * s.vx + s.vz * s.vz)
            if (s.lie >= 1f && v < 0.05f) continue
            val nx = s.x + s.vx * dt
            val nz = s.z + s.vz * dt
            if (world.blocked(nx, nz, 0.2f, s.y + 0.1f, s.y + 0.5f)) { s.vx *= -0.35f; s.vz *= -0.35f } else { s.x = nx; s.z = nz }
            s.vy -= 11f * dt
            s.y += s.vy * dt
            val g = world.groundAt(s.x, s.z, 0.1f, s.y + 0.2f)
            if (s.y <= g) {
                s.y = g
                if (s.vy < -2f) { val q = 1f - earDist(s.x, s.z) / 40f; if (q > 0.05f) sounds.crash(q * q * 0.4f, false) }
                s.vy = if (s.vy < -1.5f) -s.vy * 0.42f else 0f
                val k = max(0f, 1f - 0.9f * dt)
                s.vx *= k; s.vz *= k
                // Yavaşlayınca yana devrilir
                if (v < 2.2f) { s.lie = min(1f, s.lie + dt * 1.7f); s.vx *= max(0f, 1f - 3f * dt); s.vz *= max(0f, 1f - 3f * dt) }
            }
            if (v > 0.3f) { s.yaw = atan2(s.vx, -s.vz); s.spin += v / s.r * dt }
        }
    }
    private var carHitT = 0f

    private var missT = 0f

    /** Rakibin ıskalayan mermisi toprağa tok bir sesle gömülür; tarama yese de yalnız birkaçı duyulur. */
    private fun nearMiss(ox: Float, oy: Float, oz: Float, yaw: Float, pitch: Float, len: Float) {
        val p = player
        if (!p.alive || p.air > 0 || missT > 0f) return
        val dx = sin(yaw) * cos(pitch)
        val dy = sin(pitch)
        val dz = -cos(yaw) * cos(pitch)
        val hx = p.x - ox
        val hy = p.eyeY - 0.15f - oy
        val hz = p.z - oz
        val along = hx * dx + hy * dy + hz * dz
        if (along < 1.5f) return
        val t = min(along, len)
        val ex = hx - dx * t
        val ey = hy - dy * t
        val ez = hz - dz * t
        val d = sqrt(ex * ex + ey * ey + ez * ez)
        val passes = along <= len + 0.3f
        if (d > (if (passes) 2.6f else 3.4f)) return
        missT = 0.38f + Random.nextFloat() * 0.35f
        val v = (1.05f - d / 4f).coerceIn(0.25f, 1f)
        if (passes) sounds.bulletPass(v * 0.8f) else sounds.bulletHit(v)
        if (d < 1.2f) { shake = max(shake, 0.16f); buzz(12, 60) }
    }

    private var lastBodyT = 0f
    private var hitWhere = 2
    private var hitPX = 0f
    private var hitPY = 0f
    private var hitPZ = 0f
    private var hitDX = 0f
    private var hitDY = 0f
    private var hitDZ = 0f

    /**
     * Işın bir gövdeye çarpıyor mu? 0 yok, 1 bacak, 2 gövde, 3 kafa. lastBodyT: mesafe.
     */
    private fun hitBody(f: Fighter, ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, maxT: Float): Int {
        // Işın gövdenin yakınından bile geçmiyorsa kutulara hiç bakılmaz
        val qx = f.x - ox
        val qy = f.y + 0.9f - oy
        val qz = f.z - oz
        val al = qx * dx + qy * dy + qz * dz
        if (al < -2.5f || al > maxT + 2.5f || qx * qx + qy * qy + qz * qz - al * al > 6.3f) return 0
        if (f.prone > 0.5f) return hitLying(f, ox, oy, oz, dx, dy, dz, maxT)
        val h = f.height
        var best = maxT
        var part = 0
        val hy = f.y + h - 0.14f - 0.07f * abs(f.peek)
        // Köşeden eğilenin başı ve göğsü yana kayar
        val hk = f.peekOff
        val hx = f.x + cos(f.yaw) * hk
        val hz = f.z + sin(f.yaw) * hk
        val gx = f.x + cos(f.yaw) * hk * 0.55f
        val gz = f.z + sin(f.yaw) * hk * 0.55f
        var t = rayAabb(ox, oy, oz, dx, dy, dz, hx - 0.14f, hy - 0.14f, hz - 0.14f, hx + 0.14f, hy + 0.14f, hz + 0.14f)
        if (t in 0f..best) { best = t; part = 3 }
        t = rayAabb(ox, oy, oz, dx, dy, dz, gx - 0.25f, f.y + h * 0.5f, gz - 0.25f, gx + 0.25f, f.y + h - 0.28f, gz + 0.25f)
        if (t in 0f..best) { best = t; part = 2 }
        t = rayAabb(ox, oy, oz, dx, dy, dz, f.x - 0.2f, f.y, f.z - 0.2f, f.x + 0.2f, f.y + h * 0.5f, f.z + 0.2f)
        if (t in 0f..best) { best = t; part = 1 }
        lastBodyT = best
        return part
    }

    /** Yerde yatan: ışın gövdenin eksenlerine çevrilir; baş önde, gövde ve bacaklar arkada uzanır. */
    private fun hitLying(f: Fighter, ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, maxT: Float): Int {
        val c = cos(f.yaw)
        val s = sin(f.yaw)
        val px = (ox - f.x) * c + (oz - f.z) * s
        val pz = -(ox - f.x) * s + (oz - f.z) * c
        val py = oy - f.y
        val qx = dx * c + dz * s
        val qz = -dx * s + dz * c
        var best = maxT
        var part = 0
        var t = rayAabb(px, py, pz, qx, dy, qz, -0.14f, 0.27f, -0.24f, 0.14f, 0.55f, 0.05f)
        if (t in 0f..best) { best = t; part = 3 }
        t = rayAabb(px, py, pz, qx, dy, qz, -0.28f, 0f, -0.12f, 0.28f, 0.40f, 0.62f)
        if (t in 0f..best) { best = t; part = 2 }
        t = rayAabb(px, py, pz, qx, dy, qz, -0.34f, 0f, 0.62f, 0.34f, 0.24f, 1.35f)
        if (t in 0f..best) { best = t; part = 1 }
        lastBodyT = best
        return part
    }

    private fun rayAabb(
        ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float,
        x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float
    ): Float {
        var tmin = 0f
        var tmax = 1e9f
        val o = floatArrayOf(ox, oy, oz)
        val d = floatArrayOf(dx, dy, dz)
        val lo = floatArrayOf(x0, y0, z0)
        val hi = floatArrayOf(x1, y1, z1)
        for (i in 0..2) {
            if (abs(d[i]) < 1e-7f) {
                if (o[i] < lo[i] || o[i] > hi[i]) return -1f
            } else {
                var t1 = (lo[i] - o[i]) / d[i]
                var t2 = (hi[i] - o[i]) / d[i]
                if (t1 > t2) { val tt = t1; t1 = t2; t2 = tt }
                tmin = max(tmin, t1)
                tmax = min(tmax, t2)
                if (tmin > tmax) return -1f
            }
        }
        return tmin
    }

    /** Kask kafaya, yelek gövdeye gelen hasarı azaltır; dayanıklılığı bitince kırılır. Bacağı koruyan yoktur. */
    private fun armor(f: Fighter, dmg: Float, head: Boolean, part: Int): Float {
        val lv = if (head) f.helmet else if (part == 1) 0 else f.vest
        if (lv <= 0) return dmg
        val left = (if (head) f.helmetHp else f.vestHp) - min(dmg, 100f)
        if (head) f.helmetHp = max(0f, left) else f.vestHp = max(0f, left)
        if (left <= 0f) {
            if (head) f.helmet = 0 else f.vest = 0
            if (f === player) noteMed(if (head) "Kaskın kırıldı!" else "Yeleğin parçalandı!")
        }
        return dmg * (1f - Hava.ARMOR_CUT[lv])
    }

    private fun wear(f: Fighter, helmet: Boolean, lv: Int) {
        if (helmet) { f.helmet = lv; f.helmetHp = Hava.ARMOR_HP[lv] } else { f.vest = lv; f.vestHp = Hava.ARMOR_HP[lv] }
    }

    /** Yerdeki kask ya da yelek alınır mı: daha iyisi, ya da aynısının sağlamı. */
    private fun wants(f: Fighter, k: Int): Boolean {
        if (Hayatta.isAmmo(k)) return f.ammo[k - Hayatta.AMMO] < Hayatta.room(k - Hayatta.AMMO, f.bag)
        if (Hayatta.isNade(k)) return f.nades[k - Hayatta.NADE] < (if (f === player) Hayatta.NADE_ROOM else Weapons.NADE_MAX[k - Hayatta.NADE])
        if (k >= Hava.OPTIC) return if (f === player) optics[k - Hava.OPTIC] < 2 else f.net
        if (Hava.bagKind(k)) return Hava.gearLevel(k) > f.bag
        if (k < Hava.GEAR) return f.meds[k] < Hava.medMax(k, f.bag)
        val h = Hava.helmetKind(k)
        val lv = Hava.gearLevel(k)
        val have = if (h) f.helmet else f.vest
        return lv > have || lv == have && (if (h) f.helmetHp else f.vestHp) < Hava.ARMOR_HP[lv] * 0.6f
    }

    /** part: 1 bacak, 2 gövde, 3 kafa. (px, pz): patlamada itme yönü; mermide vurandan vurulana doğrudur. */
    private fun damage(f: Fighter, dmg: Float, from: Fighter, head: Boolean, nade: Boolean = false, px: Float = f.x - from.x, pz: Float = f.z - from.z, part: Int = 2, gas: Boolean = false) {
        if (ghost || !f.alive) return
        if (nm == 2) {
            // Canı odayı kuran telefon hesaplar: vurduğumuzu ona bildiririz
            if (!gas && !nade && from === player && f !== player) net.send(Net.pack(Net.HIT) { o -> o.writeByte(f.nid); o.writeFloat(dmg); o.writeBoolean(head); o.writeByte(part); o.writeFloat(px); o.writeFloat(pz) })
            return
        }
        if (f.protT > 0f || f.air > 0) return
        var hurt = if (gas || byCar) dmg else armor(f, dmg, head && !nade, part)
        if (mode == SURVIVE && !gas) {
            // Aracın gövdesi mermiyi yavaşlatır; botların birbirini eleme hızı alanın daralmasına uydurulur
            if (f.car != null && !byCar) hurt *= if (f.car!!.moto) 0.9f else 0.55f
            if (f.ai != null && from.ai != null) hurt *= pace
        }
        val left = max(0f, f.hp - hurt)
        if (nm == 1) net.send(Net.pack(Net.HURT) { o ->
            o.writeByte(f.nid); o.writeByte(from.nid); o.writeFloat(hurt); o.writeFloat(left)
            o.writeByte((if (head) 1 else 0) or (if (nade) 2 else 0) or (if (gas) 4 else 0)); o.writeByte(part); o.writeFloat(px); o.writeFloat(pz)
        })
        wound(f, hurt, left, from, head, nade, px, pz, part, gas)
    }

    /** Hasarın sonucu: can, tepki, ses, ölüm, öldürme yazısı ve oyunun kuralları. */
    private fun wound(f: Fighter, hurt: Float, left: Float, from: Fighter, head: Boolean, nade: Boolean, px: Float, pz: Float, part: Int, gas: Boolean) {
        // Merminin gittiği yön, vurulanın gövdesine göre
        val pl = max(0.01f, sqrt(px * px + pz * pz))
        val rt = (px * cos(f.yaw) + pz * sin(f.yaw)) / pl
        val fw = (px * sin(f.yaw) - pz * cos(f.yaw)) / pl
        f.hitX = rt
        f.hitZ = -fw
        f.hitPart = part
        f.hitT = HIT_T
        if (!gas) {
            // Gövde merminin gittiği yöne savrulur, yay gibi toparlanır; omuzdan vurulan burulur
            val hard = (if (nade) 1.5f else 0.62f + hurt * 0.009f).coerceAtMost(1.6f) * (if (part == 1) 0.45f else if (part == 3) 0.7f else 1f)
            f.flVX += rt * 5.2f * hard
            f.flVZ += -fw * 5.2f * hard
            f.flVT += (Random.nextFloat() * 2f - 1f) * 5f * hard
            if (part == 1) { f.limp = 1f; f.limpSide = if (Random.nextBoolean()) 1f else -1f }
            blot(f, part, fw, rt)
        }
        val real = min(f.hp, hurt)
        f.hp = left
        if (f !== player) {
            if (from === player) {
                hitMark = if (f.alive) 0.25f else 0.42f
                hitKill = !f.alive
                hitHead = head
                if (head) sounds.headDing() else sounds.hitTick()
                dmgTexts.add(DmgText(f.x, f.y + f.height + 0.15f, f.z, kotlin.math.ceil(real).toInt(), head))
                if (dmgTexts.size > 12) dmgTexts.removeAt(0)
            }
            // Sesleri seyrelt: makineliyle saniyede 10+ isabette ses kanalları dolup takılma yapıyordu
            val death = !f.alive
            if (mode == SURVIVE && earDist(f.x, f.z) > 32f) {}
            else if (death || painT <= 0f || fleshT <= 0f) {
                sounds.enemyPain(if (mode == SURVIVE) 1f - earDist(f.x, f.z) / 34f else hearVol(f), death, death || painT <= 0f, fleshT <= 0f || death)
                if (death || painT <= 0f) painT = 0.45f
                fleshT = 0.09f
            }
            // Vurulan bot saldırganın yerini öğrenir
            val b = f.ai
            if (b != null && from !== f && from.team != f.team) {
                b.lastX = from.x
                b.lastZ = from.z
                b.dangerT = 9f
                if (mode == SURVIVE && f.alive && !busy(f)) {
                    // Vurulan ya sipere kaçar ya da canı yerindeyse karşılık verir
                    val far = dist(f.x, f.z, from.x, from.z)
                    if (b.fleeT <= 0f && (f.hp < 55f || b.state != B_FIGHT && far > 28f) && seekCover(f, b)) {}
                    else if (b.state != B_FIGHT && b.fleeT <= 0f && far < 45f) botApproach(f, from.x, from.z)
                } else if (b.state != B_FIGHT && !busy(f)) {
                    botApproach(f, from.x, from.z)
                }
                if (f.alive && b.fleeT <= 0f) f.yaw = atan2(from.x - f.x, -(from.z - f.z))
            }
        } else {
            hurtT = 0.6f
            sounds.hurt()
            viewRoll = (viewRoll + rt * (0.035f + hurt * 0.0012f)).coerceIn(-0.12f, 0.12f)
            buzz(if (f.alive) 55 else 260, if (f.alive) 170 else 255)
            if (from !== f) hurtAngle = atan2(from.x - f.x, -(from.z - f.z)) - f.yaw
            if (!gas) player.pitch += 0.03f
        }
        if (f.alive && f.team == player.team) {
            if (f.hp < 35f && !f.helpSaid && teamAlive(f.team) > 1) {
                if (voiceT <= 0f) { f.helpSaid = true; say(f, V_HELP) }
            } else if (f.hurtSayT <= 0f && voiceT <= 0f) {
                f.hurtSayT = 9f
                say(f, V_HURT)
            }
        }
        if (!f.alive && from !== f && from.team != f.team) {
            from.kills++
            from.money += 300
            if (from === player) tally.kill(from.weapon, head && !nade, nade)
            val said = from === player && reward(head && !nade, nade, from.weapon.id)
            if (from === player) {
                // Kimi vurduğu ekrandan ve sesten hemen anlaşılsın
                killPopName = f.name
                killPopHead = head && !nade
                killPopN = streak
                killPopT = KILL_POP
                sounds.kill()
                buzz(70, 190)
            }
            if (!said) say(from, V_KILL)
        }
        if (!f.alive) {
            f.deaths++
            // Yığılma bu darbeyle başlar (çizici: Beden)
            val gun = from.weapon
            val fb = f.fallBy
            fb[0] = px / pl; fb[1] = pz / pl
            fb[2] = if (gas) 0f else if (nade) 3.4f else if (gun.scope) 3f else if (gun.pellets > 1) 2.8f else if (gun.slot >= 2) 1.2f else 1.3f + gun.damage * 0.015f
            fb[3] = if (nade) 2.6f else if (gun.pellets > 1 || gun.scope) 0.35f else 0f
            fb[4] = if (gas) 0.55f else if (nade || head) 0.05f else 0.22f + Random.nextFloat() * 0.18f
            fb[5] = f.vx; fb[6] = f.vz
            val how = if (byBlast) "Araç patlaması" else if (gas) "Zehirli gaz" else if (byCar) (if (from === f) "Kaza" else "Araçla çarptı") else if (nade) "El bombası" else from.weapon.name + if (head) " • kafa" else ""
            feed.add(Feed(if (from === f) "" else from.name, from.team, how, f.name, f.team, if (gas) I_GAS else if (byCar) I_CAR else if (nade) 5 else from.weapon.id, head && !nade))
            if (feed.size > 5) feed.removeAt(0)
            if (f === player) {
                aiming = false
                input.aim = false
                input.fire = false
                aimName = ""
                killer = if (from === f) null else from
                killerHp = kotlin.math.ceil(from.hp).toInt()
                killerHow = how
                killT = if (from === f) 0f else KILLCAM
                diedInGas = gas
                putAwayNade()
            }
            f.deathClip = when {
                head || nade -> if (fw > 0.2f) (if (rt > 0f) "death3" else "death6") else "death4"
                fw > 0.55f -> if (Random.nextBoolean()) "death3" else "death6"
                fw < -0.6f -> arrayOf("death", "death2", "death4", if (rt > 0f) "death5" else "death7")[Random.nextInt(4)]
                rt > 0f -> "death5"
                else -> "death7"
            }
            if (mode != RACE && mode != SURVIVE) dropGun(f, px / pl, pz / pl)
            layDown(f)
            if (ffa) { soloDeath(f, from); return }
            if (mode == BOMB) { bombDeath(f, from, head); return }
            val solo = teamSize == 1
            when {
                teamAlive(1) == 0 -> endRound(1, if (solo) (if (from === f) "Rakip kendi bombasıyla öldü! Round senin." else if (head) "Kafadan vurdun! Roundu kazandın." else "Rakibi vurdun! Roundu kazandın.")
                    else "Rakip takım yok edildi! Round sizin.")
                teamAlive(0) == 0 -> endRound(2, if (solo) (if (from === player) "Kendi bomban seni öldürdü! Round rakibin." else "Vuruldun! Round rakibin.")
                    else "Takımın yok edildi! Round rakibin.")
                f === player -> {}
                f.team == 1 -> showMsg((if (from === player) "${f.name} vuruldu! " else "${f.name} düştü! ") + "Kalan rakip: ${teamAlive(1)}")
                else -> showMsg("${f.name} (takım arkadaşın) düştü! Kalan: ${teamAlive(0)}")
            }
        }
    }

    /** Ölen durur; bedenin nereye yığılacağını fizik belirler (Beden), üst üste binenler orada ayrılır. */
    private fun layDown(f: Fighter) {
        f.vx = 0f
        f.vz = 0f
    }

    /** Vurulan yere kan lekesi: part 1 bacak, 2 gövde, 3 kafa; fw merminin gövdeye göre ileri yönü (artı: arkadan vuruldu). */
    private fun blot(f: Fighter, part: Int, fw: Float, rt: Float) {
        val o = f.blotN % 3 * 4
        f.blotN++
        val b = f.blots
        val back = if (fw > 0f) 1f else -1f
        when (part) {
            3 -> { b[o] = -rt * 0.08f; b[o + 1] = 1.56f; b[o + 2] = back * 0.12f; b[o + 3] = 0.10f }
            1 -> { b[o] = f.limpSide * 0.114f; b[o + 1] = 0.55f + Random.nextFloat() * 0.28f; b[o + 2] = back * 0.10f; b[o + 3] = 0.10f }
            else -> { b[o] = (Random.nextFloat() - 0.5f) * 0.26f - rt * 0.06f; b[o + 1] = 1.12f + Random.nextFloat() * 0.32f; b[o + 2] = back * 0.16f; b[o + 3] = 0.105f + Random.nextFloat() * 0.04f }
        }
    }

    /** Kafadan, bıçakla ve üst üste öldürmede ekrana yazı ve özel ses. Söz çalındıysa true. */
    private fun reward(head: Boolean, nade: Boolean, gun: Int): Boolean {
        streak++
        streakT = STREAK_T
        val multi = streak >= 2
        award = when {
            streak >= 4 -> if (streak == 4) "DÖRTLÜ!" else "DURDURULAMIYOR!"
            streak == 3 -> "ÜÇLÜ!"
            streak == 2 -> "İKİLİ!"
            head -> "KAFADAN!"
            nade -> "BOMBAYLA!"
            gun == Weapons.knife.id -> "BIÇAKLADIN!"
            gun == Weapons.fist.id -> "YUMRUKLADIN!"
            else -> return false
        }
        awardSub = if (!multi) (if (ffa) "" else "+300$") else if (head) "$streak öldürme  •  kafadan" else "$streak öldürme"
        awardT = 1.9f
        sounds.medal(if (multi) min(3, streak) else 1)
        if (multi) buzz(90, 200)
        if (!multi && !head) return false
        voiceT = 2f
        sounds.say(if (multi) 3 + min(4, streak) else 4, 1f, 1f)
        return true
    }

    /** Silahı içindeki mermiyle yere düşürür; elinde bıçak varsa taşıdığı silah düşer. */
    private fun dropGun(f: Fighter, dx: Float, dz: Float, s: Int = if (f.melee) (if (f.primary != null) 1 else 0) else f.slot) {
        if (nm == 2 && !giving) return
        val fx = sin(f.yaw)
        val fz = -cos(f.yaw)
        val w = (if (s == 1) f.primary else f.side) ?: return
        if (w.slot >= 2) return
        val it = Drop(w, f.x + fx * 0.25f, f.y + f.height * 0.68f, f.z + fz * 0.25f, -Math.toDegrees(f.yaw.toDouble()).toFloat(), f.mag[s], f.reserve[s])
            it.optic = optic(f, s)
            // Yedek mermi çantada kalır, silahla gitmez
            if (f.strict) it.reserve = 0
            if (hava) f.fit[s] = -1
            it.vx = dx * 0.7f + fx * 0.9f + (Random.nextFloat() - 0.5f) * 0.7f
            it.vz = dz * 0.7f + fz * 0.9f + (Random.nextFloat() - 0.5f) * 0.7f
            it.vy = 0.8f
            it.spin = (Random.nextFloat() - 0.5f) * 260f
            it.side = if (Random.nextBoolean()) 88f else -88f
        if (nm == 2) { net.send(Net.pack(Net.DROP_REQ) { o -> putDrop(o, it) }); return }
        drops.add(it)
        trimDrops()
    }

    private fun trimDrops() {
        if (drops.size <= (if (mode == SURVIVE) 900 else if (mode == DROP) 44 else 16)) return
        // Önce ölenlerden kalanlar gider, evlerdeki silahlar yerinde kalır
        val i = drops.indexOfFirst { !it.house }
        drops.removeAt(if (i >= 0) i else 0)
    }

    /** Yakındaki silahlardan oyuncunun baktığına en yakın olanı bulur. */
    private fun findDrop() {
        if (mode == SURVIVE && phase == LIVE) { lookAround(); return }
        if (mode == DROP) { val p = player; nearGap = if (phase == LIVE && p.alive && p.air == 0 && p.landT <= 0f && p.onGround && !input.prone && p.prone < 0.1f) gapAhead(p) else null }
        if (around.isNotEmpty()) around = emptyList()
        val p = player
        var best: Drop? = null
        var bestS = Float.MAX_VALUE
        if (phase == LIVE && p.alive && !nadeOut && useT <= 0f && mode != SURVIVE) for (d in drops) {
            if (!d.rest || abs(d.y - p.y) > 1.3f) continue
            val l = dist(d.x, d.z, p.x, p.z)
            if (l > PICK_R) continue
            // Aynı silah varsa yalnızca eksik mermi alınır
            val q = slotFor(d.w)
            if (has(d.w) && (d.mag + d.reserve <= 0 || p.reserve[q] >= d.w.reserve)) continue
            val s = l + 0.5f * abs(angDiff(atan2(d.x - p.x, -(d.z - p.z)), p.yaw))
            if (s < bestS && world.clear(p.x, p.eyeY, p.z, d.x, d.y + 0.12f, d.z)) { bestS = s; best = d }
        }
        pickAmmo = best != null && has(best.w)
        pick = best
    }

    /** Alınan silahın konacağı yuva: paraşüt türünde eldekinin yerine geçer. */
    private fun slotFor(w: Weapon) = if (mode == SURVIVE) (if (player.primary == null && w.slot == 1) 1 else if (player.sidearm == null) 0 else if (player.primary == null) 1 else if (player.slot == 1) 1 else if (player.slot == 0) 0 else w.slot)
        else if (mode != DROP) w.slot else if (player.primary === w || player.side !== w && player.slot == 1) 1 else 0

    private fun has(w: Weapon) = if (hava) player.primary === w || player.side === w else if (w.slot == 1) player.primary === w else player.side === w

    /** Yerdeki silahı alır; aynı yerdeki eski silahı yere bırakır. */
    private fun takeDrop() {
        val d = pick ?: return
        val p = player
        if (phase != LIVE || !p.alive || nadeOut || d !in drops) return
        val s = slotFor(d.w)
        pick = null
        if (has(d.w)) {
            val n = min(d.w.reserve - p.reserve[s], d.mag + d.reserve)
            p.reserve[s] += n
            val left = d.mag + d.reserve - n
            d.mag = min(left, d.w.mag)
            d.reserve = left - d.mag
            if (nm == 2) net.send(Net.pack(Net.DROP_SET) { o -> o.writeInt(d.id); o.writeShort(d.mag); o.writeShort(d.reserve) })
            sounds.magIn(1f)
            buzz(18, 80)
            return
        }
        // Aynı silaha iki kişi uzanabilir: kimin aldığına odayı kuran karar verir
        if (nm == 2) { net.send(Net.pack(Net.TAKE) { it.writeInt(d.id) }); triggerHeld = true; return }
        drops.remove(d)
        takeGun(d.w, d.mag, d.reserve, d.optic)
    }

    private fun takeGun(w: Weapon, mag: Int, reserve: Int, optic: Int) {
        val p = player
        val s = slotFor(w)
        giving = true
        if (s == 0 || p.primary != null) dropGun(p, 0f, 0f, s)
        giving = false
        p.give(w, s)
        p.mag[s] = mag
        p.reserve[s] = reserve
        p.fit[s] = optic
        p.singleMode = false
        p.reloadT = 0f
        p.reloadStage = 0
        p.shellPend = false
        p.pumping = false
        p.cooldown = 0f
        stabT = 0f
        aiming = false
        input.aim = false
        triggerHeld = true
        tickDraw(p, 0f)
        buzz(25, 110)
    }

    private fun updateDrops(dt: Float) {
        for (d in drops) {
            if (d.rest) continue
            d.vy -= 9.8f * dt
            val nx = d.x + d.vx * dt
            val nz = d.z + d.vz * dt
            if (world.blocked(nx, nz, 0.12f, d.y - 0.02f, d.y + 0.1f)) { d.vx *= -0.2f; d.vz *= -0.2f } else { d.x = nx; d.z = nz }
            val y0 = d.y
            d.y += d.vy * dt
            d.yaw += d.spin * dt
            d.roll += (d.side - d.roll) * min(1f, dt * 7f)
            d.pitch = -d.vy * 5f
            val g = world.groundAt(d.x, d.z, 0.05f, y0)
            if (d.y > g) continue
            d.y = g
            d.roll = d.side
            d.pitch = 0f
            if (d.vy < -1.6f) {
                sounds.casing((1f - earDist(d.x, d.z) / 14f).coerceIn(0f, 0.8f), 0.55f)
                d.vy *= -0.22f
                d.vx *= 0.5f
                d.vz *= 0.5f
                d.spin *= 0.4f
            } else d.rest = true
        }
    }

    /** Tepede çatı var mı, duvarlar ne kadar yakın: silah sesinin yankısını belirler. */
    private fun feelRoom() {
        val y = player.eyeY
        world.raycast(player.x, y, player.z, 0.02f, 1f, 0.02f, 14f, roomHit)
        val r = world.indoor
        val roof = roomHit.hit || (player.x > r[0] && player.z > r[1] && player.x < r[2] && player.z < r[3] && y < r[4])
        indoorK = if (roof) 1f else 0f
    }

    /** Bir savaşçının çıkardığı sesin oyuncunun kulağındaki şiddeti. */
    /** Şarjör ve kurma sesi yalnızca birkaç metreden duyulur; kendi silahın tam ses. */
    private fun mechVol(f: Fighter): Float {
        if (f === player) return 1f
        val k = 1f - earDist(f.x, f.z) / 9f
        return if (k <= 0f) 0f else 0.7f * k * k
    }

    /** Yolda olan atış sesi ya da yankısı. */
    private class LateShot(var t: Float, val kind: Int, val vol: Float, val pan: Float, val echo: Boolean)
    private val late = ArrayList<LateShot>()
    private var echoT = 0f
    private var waterT = 0f

    /** Sesin geldiği yan: -1 sol, 1 sağ; dibindeki ses iki kulaktan duyulur. */
    private fun panOf(x: Float, z: Float): Float {
        val e = spec ?: player
        val dx = x - e.x
        val dz = z - e.z
        val d = sqrt(dx * dx + dz * dz)
        if (d < 0.5f) return 0f
        return (dx * cos(e.yaw) + dz * sin(e.yaw)) / d * min(1f, d / 8f) * 0.75f
    }

    private fun lateSounds(dt: Float) {
        if (echoT > 0f) echoT -= dt
        var i = late.size
        while (--i >= 0) {
            val s = late[i]
            s.t -= dt
            if (s.t > 0f) continue
            late.removeAt(i)
            if (s.echo) sounds.echo(s.kind, s.vol, s.pan) else sounds.weapon(s.kind, s.vol, false, s.pan)
        }
        if (world.id == World.KARAYEL && player.air == 0) {
            waterT -= dt
            if (waterT <= 0f) {
                waterT = 1.35f
                for (q in World.FALLS) { val v = 1f - earDist(q[0], q[1]) / 75f; if (v > 0.05f) sounds.water(v * v * 0.6f, panOf(q[0], q[1])) }
            }
        }
    }

    private fun hearVol(f: Fighter): Float {
        // Dev haritada silah sesi uzaktan boğuk duyulur, çok uzaktan hiç duyulmaz
        if (mode == SURVIVE) { val k = max(0f, 1f - earDist(f.x, f.z) / 170f); return k * k * k }
        return (1f - earDist(f.x, f.z) / 22f).coerceIn(0.08f, 1f)
    }

    /** Kulak kameradadır: ölünce izlenen kişinin yanındaki sesler duyulur. */
    private fun earDist(x: Float, z: Float): Float {
        val s = spec
        // Havadan yerdeki sesler uzaktan gelir
        val h = if (player.air > 0) player.y else 0f
        val d = if (s != null) dist(s.x, s.z, x, z) else dist(player.x, player.z, x, z)
        return if (h > 0f) sqrt(d * d + h * h) else d
    }

    private fun dist(ax: Float, az: Float, bx: Float, bz: Float): Float {
        val dx = ax - bx
        val dz = az - bz
        return sqrt(dx * dx + dz * dz)
    }

    // ================= El bombası, kan, hasar sayısı =================

    /** El bombası atar: hız ve yön bakış yönünden. */
    private fun throwGrenade(f: Fighter, yaw: Float, pitch: Float, speed: Float, kind: Int = 0) {
        if (f.nades[kind] <= 0 || !f.alive || f.reloadT > 0f) return
        f.nades[kind]--
        f.cooldown = max(f.cooldown, 0.7f + f.weapon.interval)
        val dx = sin(yaw) * cos(pitch)
        val dy = sin(pitch)
        val dz = -cos(yaw) * cos(pitch)
        val sx = f.x + sin(yaw) * 0.3f
        val sz = f.z - cos(yaw) * 0.3f
        grenades.add(Grenade(sx, f.eyeY - 0.1f, sz, dx * speed + f.vx * 0.5f, dy * speed + 1.2f, dz * speed + f.vz * 0.5f, f, kind).also { if (kind != 0) it.fuse = Weapons.NADE_FUSE[kind] })
        say(f, V_NADE)
    }

    // ---- Oyuncunun bombası: ele al → ateşe basılı tut (pim çekilir, 6 sn) → bırakınca atılır ----

    private var nadeFinger = false
    private var arcClock = 0f

    /** Bomba düğmesi: ilk basışta eldeki ilk tür, sonraki basışta sıradaki tür, bitince silaha dönülür. Pim çekildiyse vazgeçer. */
    private fun nextNade() {
        if (phase != LIVE) return
        stopHeal(player)
        val from = if (nadeOut) nadeKind + 1 else 0
        val k = (from..2).firstOrNull { player.nades[it] > 0 }
        when {
            nadeOut && (k == null || cookT >= 0f) -> cancelNade()
            k == null -> showMsg("Bomban yok")
            else -> takeNade(k)
        }
    }

    private fun takeNade(k: Int) {
        nadeKind = k
        nadeOut = true
        cookT = -1f
        nadeRaise = 0.35f
        throwT = 0f
        arcN = 0
        aiming = false
        input.aim = false
        player.reloadT = 0f
        player.shellPend = false
        player.pumping = false
        triggerHeld = true
        sounds.magOut(1.3f)
    }

    private fun putAwayNade() {
        nadeOut = false
        windT = -1f
        cookT = -1f
        throwT = 0f
        arcN = 0
    }

    /** Vazgeç: pim yerine takılır, bomba cepte kalır, silah ele gelir. */
    private fun cancelNade() {
        if (!nadeOut || windT >= 0f) return
        putAwayNade()
        nadeFinger = true
        player.cooldown = player.weapon.interval + 0.35f
        sounds.magIn(1.3f)
    }

    private fun updateNade(dt: Float) {
        val p = player
        if (nadeRaise > 0f) nadeRaise -= dt
        if (cookT < 0f) {
            if (!input.fire) triggerHeld = false
            else if (!triggerHeld && nadeRaise <= 0f) {
                cookT = FUSE
                sounds.rackBack(1.7f)
            }
            if (cookT < 0f) return
        }
        val kind = nadeKind
        val before = cookT
        // Sis ve flaş elde beklerken açılmaz: süre atılınca başlar
        if (kind == Weapons.HE) cookT -= dt
        if (cookT <= 0f) {
            // Çok bekledi: elinde patladı
            putAwayNade()
            nadeFinger = true
            p.grenades--
            val g = Grenade(p.x, p.y + p.height * 0.55f, p.z, 0f, 0f, 0f, p)
            // Ağda hasarı odayı kuran hesaplar: bomba ona da gitsin
            if (nm == 0) explode(g) else { g.fuse = 0.02f; grenades.add(g) }
            return
        }
        // Her saniye, son iki saniyede yarım saniyede bir tık sesi
        val k = if (cookT < 2f) 2f else 1f
        if ((before * k).toInt() != (cookT * k).toInt()) sounds.click(if (cookT < 2f) 1f else 0.6f)
        if (windT < 0f) {
            if (input.fire) { predict(aimedNade()); return }
            // Parmak kalktı: kol kulağın yanından öne savrulur, bomba yolun ortasında elden çıkar
            windT = THROW_OUT
            arcN = 0
            sounds.slideForward(1.5f)
        }
        windT -= dt
        if (windT > 0f) return
        val g = aimedNade()
        g.fuse = if (kind == Weapons.HE) cookT else Weapons.NADE_FUSE[kind]
        grenades.add(g)
        p.nades[kind]--
        putAwayNade()
        throwT = THROW_END
        triggerHeld = false
        p.cooldown = p.weapon.interval + 0.75f
        say(p, V_NADE)
    }

    /** Şu anki bakışla atılacak bomba: sağ elden çıkar, bakılan yönün biraz üstüne gider. */
    private fun aimedNade(): Grenade {
        val p = player
        val pi = (p.pitch + 0.12f).coerceAtMost(1.45f)
        val dx = sin(p.yaw) * cos(pi)
        val dz = -cos(p.yaw) * cos(pi)
        var sx = p.x + sin(p.yaw) * 0.25f + cos(p.yaw) * 0.16f
        var sz = p.z - cos(p.yaw) * 0.25f + sin(p.yaw) * 0.16f
        var sy = p.eyeY - 0.08f
        if (solidAt(sx, sy, sz)) { sx = p.x; sz = p.z; if (solidAt(sx, sy, sz)) sy = p.y + p.height * 0.6f }
        return Grenade(sx, sy, sz, dx * THROW_SPEED + p.vx * 0.5f, sin(pi) * THROW_SPEED + 1.2f, dz * THROW_SPEED + p.vz * 0.5f, p, nadeKind)
    }

    private val ghostNade = Grenade(0f, 0f, 0f, 0f, 0f, 0f, player)

    /** Yol çizgisi gerçek atışla aynı hesabı kullanır: ikinci yere değişe, durmaya ya da patlamaya kadar. */
    private fun predict(from: Grenade) {
        val g = ghostNade
        g.set(from)
        arc[0] = g.x; arc[1] = g.y; arc[2] = g.z
        var n = 1
        var i = 0
        var hits = 0
        val steps = (min(if (nadeKind == Weapons.HE) cookT else Weapons.NADE_FUSE[nadeKind], 3.4f) / NADE_STEP).toInt()
        while (i < steps && n < arc.size / 3) {
            val vy = g.vy
            val hit = stepNade(g)
            i++
            if (hit > 0f || i % 3 == 0) { arc[n * 3] = g.x; arc[n * 3 + 1] = g.y; arc[n * 3 + 2] = g.z; n++ }
            if (vy < 0f && g.vy >= 0f && ++hits >= 2) break
        }
        arcN = n
    }

    /** Boş kovan sağa ve yukarı fırlar. */
    private fun eject(f: Fighter) {
        if (f !== player && earDist(f.x, f.z) > 16f) return
        val w = f.weapon
        val kind = if (w.pellets > 1) 2 else if (w.scope) 3 else if (w.like == 2 || w.id == 8 || w.id == 9) 1 else 0
        val yaw = f.yaw
        val fx = sin(yaw)
        val fz = -cos(yaw)
        val rx = cos(yaw)
        val rz = sin(yaw)
        val x: Float
        val y: Float
        val z: Float
        if (f === player && gunDrawn) { x = portPos[0]; y = portPos[1]; z = portPos[2] } else {
            x = f.x + fx * 0.35f + rx * 0.16f; y = f.eyeY - 0.22f; z = f.z + fz * 0.35f + rz * 0.16f
        }
        val side = 1.5f + Random.nextFloat() * 0.9f
        val fw = -0.45f + Random.nextFloat() * 0.5f
        casings.add(Casing(x, y, z, rx * side + fx * fw + f.vx, 1.5f + Random.nextFloat() * 0.9f, rz * side + fz * fw + f.vz, kind, f === player))
        if (casings.size > 45) casings.removeAt(0)
    }

    private fun muzzleSmoke(f: Fighter) {
        if (f !== player && earDist(f.x, f.z) > 16f) return
        val yaw = f.yaw
        val pi = if (f === player || f.net) f.pitch else f.ai?.aimPitch ?: 0f
        val dx = sin(yaw) * cos(pi)
        val dy = sin(pi)
        val dz = -cos(yaw) * cos(pi)
        val k = if (f.weapon.pellets > 1 || f.weapon.scope) 1.7f else 1f
        if (f === player) { if (gunDrawn) fx.gunSmoke(muzzlePos[0], muzzlePos[1], muzzlePos[2], dx, dy, dz, k * 0.7f) }
        else fx.gunSmoke(f.x + dx * 0.85f + cos(yaw) * 0.12f, f.eyeY - 0.15f + dy * 0.85f, f.z + dz * 0.85f + sin(yaw) * 0.12f, dx, dy, dz, k)
    }

    private fun updateCasings(dt: Float) {
        for (c in casings) {
            c.life -= dt
            if (c.rest) continue
            c.vy -= 9.8f * dt
            val nx = c.x + c.vx * dt
            val nz = c.z + c.vz * dt
            if (solidAt(nx, c.y + 0.07f, nz)) { c.vx *= -0.3f; c.vz *= -0.3f } else { c.x = nx; c.z = nz }
            c.y += c.vy * dt
            c.yaw += c.spinY * dt
            c.pitch += c.spinP * dt
            val r = if (c.kind == 2) 0.014f else 0.008f
            val g = world.groundAt(c.x, c.z, 0.005f, c.y - 0.35f) + r
            if (c.y > g || c.vy > 0f) continue
            c.y = g
            if (c.bounces == 0 && (c.mine || earDist(c.x, c.z) < 5f)) sounds.casing(if (c.mine) 0.35f else 0.2f, if (c.kind == 2) 0.7f else 1f)
            c.bounces++
            c.vy = -c.vy * 0.36f
            c.vx *= 0.6f
            c.vz *= 0.6f
            c.spinP *= 0.6f
            if (c.vy < 0.45f || c.bounces > 4) { c.rest = true; c.pitch = 0f }
        }
        casings.removeAll { it.life <= 0f }
    }

    private fun near(x: Float, y: Float, z: Float): Box? {
        for (b in world.near(x, z)) if (x > b.x0 - 0.05f && x < b.x1 + 0.05f && y > b.y0 - 0.05f && y < b.y1 + 0.05f && z > b.z0 - 0.05f && z < b.z1 + 0.05f) return b
        return null
    }

    private fun solidAt(x: Float, y: Float, z: Float): Boolean {
        if (x < 0.05f || z < 0.05f || x > world.W - 0.05f || z > world.D - 0.05f) return true
        for (b in world.near(x, z)) {
            if (x > b.x0 - 0.05f && x < b.x1 + 0.05f && y > b.y0 - 0.05f && y < b.y1 + 0.05f && z > b.z0 - 0.05f && z < b.z1 + 0.05f) return true
        }
        return false
    }

    private fun updateEffects(dt: Float) {
        // Hasar sayıları
        for (d in dmgTexts) d.life -= dt
        dmgTexts.removeAll { it.life <= 0f }
        // Patlamalar
        for (b in blasts) b.life += dt
        blasts.removeAll { it.life > 1.2f }
        for (q in clouds) q.life += dt
        clouds.removeAll { it.life >= Cloud.LIFE }
        for (s in scorches) s.life -= dt
        scorches.removeAll { it.life <= 0f }
        fx.update(dt)
        updateCasings(dt)
        // Kan
        for (b in bloods) {
            b.life -= dt
            if (b.stuck) continue
            b.vy -= 9.8f * dt
            val nx = b.x + b.vx * dt
            val ny = b.y + b.vy * dt
            val nz = b.z + b.vz * dt
            if (ny <= 0.01f || solidAt(nx, ny, nz)) {
                b.stuck = true
                b.nx = 0f; b.ny = 1f; b.nz = 0f
                if (ny <= 0.01f) { b.x = nx; b.z = nz; b.y = 0f }
                else {
                    val k = near(nx, ny, nz)
                    // Görünmeyen çarpışma kutusunda leke havada kalırdı
                    if (k == null || k.color == 0 && k.mat == Mat.PLAIN) { b.life = 0f; continue }
                    if (b.y >= k.y1) b.y = k.y1
                    else if (b.x < k.x0) { b.x = k.x0; b.nx = -1f; b.ny = 0f } else if (b.x > k.x1) { b.x = k.x1; b.nx = 1f; b.ny = 0f }
                    else if (b.z < k.z0) { b.z = k.z0; b.nz = -1f; b.ny = 0f } else if (b.z > k.z1) { b.z = k.z1; b.nz = 1f; b.ny = 0f }
                    else { b.life = 0f; continue }
                }
                b.size = 0.025f + Random.nextFloat() * 0.055f
                b.life = 14f + Random.nextFloat() * 8f
            } else {
                b.x = nx; b.y = ny; b.z = nz
            }
        }
        bloods.removeAll { it.life <= 0f }
        if (bloods.size > 110) bloods.subList(0, bloods.size - 110).clear()
        // El bombaları: sekerek yuvarlanır, süresi dolunca patlar
        if (phase != LIVE && phase != ROUND_END) return
        val it = grenades.iterator()
        while (it.hasNext()) {
            val g = it.next()
            g.fuse -= dt
            // Kare hızından bağımsız sabit adım: atış, yol çizgisiyle birebir aynı gider
            g.acc += dt
            while (g.acc >= NADE_STEP) {
                g.acc -= NADE_STEP
                val hit = stepNade(g)
                if (hit > 1.2f) bounce(g, hit)
            }
            g.spin += dt * sqrt(g.vx * g.vx + g.vz * g.vz) * 6f
            if (g.fuse <= 0f) {
                it.remove()
                when (g.kind) { Weapons.SMOKE -> openSmoke(g); Weapons.FLASH -> openFlash(g); else -> explode(g) }
            }
        }
    }

    /** Bombayı bir adım ilerletir; çarptıysa çarpma hızını döndürür. Tavan yalnızca gerçekten tavan olan yerdedir. */
    private fun stepNade(g: Grenade): Float {
        val h = NADE_STEP
        var hit = 0f
        g.vy -= 12f * h
        var nx = g.x + g.vx * h
        if (solidAt(nx, g.y, g.z)) { hit = abs(g.vx); g.vx = -g.vx * 0.45f; nx = g.x }
        var nz = g.z + g.vz * h
        if (solidAt(nx, g.y, nz)) { hit = max(hit, abs(g.vz)); g.vz = -g.vz * 0.45f; nz = g.z }
        var ny = g.y + g.vy * h
        if (ny < 0.06f || solidAt(nx, ny, nz)) {
            val v = abs(g.vy)
            hit = max(hit, v)
            if (g.vy < 0f) {
                // Sert düşüşte hız kaybeder, sonra yuvarlanarak yavaşlar
                val k = if (v > 0.7f) 0.68f else 0.965f
                g.vx *= k
                g.vz *= k
            }
            g.vy = if (v > 0.7f) -g.vy * 0.4f else 0f
            ny = g.y.coerceAtLeast(0.06f)
        }
        g.x = nx; g.y = ny; g.z = nz
        return hit
    }

    private fun bounce(g: Grenade, speed: Float) =
        sounds.grenadeBounce((1f - earDist(g.x, g.z) / 18f).coerceIn(0.05f, 0.8f) * min(1f, speed / 8f))

    // ---- Sis ve flaş ----

    private fun openSmoke(g: Grenade) {
        val floor = world.groundAt(g.x, g.z, 0.05f, g.y)
        clouds.add(Cloud(g.x, floor, g.z))
        fx.smokeCloud(g.x, floor, g.z, Cloud.LIFE)
        sounds.smokeHiss(1f - earDist(g.x, g.z) / 26f)
    }

    /** (x,y,z) noktası sisin ne kadar içinde: 0 dışarıda, 1 göz gözü görmez. */
    private fun smokeAt(x: Float, y: Float, z: Float): Float {
        var best = 0f
        for (c in clouds) {
            val dx = x - c.x
            val dy = (y - c.y - 1.2f) * 1.1f
            val dz = z - c.z
            best = max(best, (c.r - sqrt(dx * dx + dy * dy + dz * dz)) / 0.9f)
        }
        return best.coerceIn(0f, 1f)
    }

    /** İki nokta arasında görüşü kesecek kadar sis var mı? Dibindeki rakip sisin içinde de görünür. */
    fun smoked(ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float): Boolean {
        if (clouds.isEmpty()) return false
        val dx = bx - ax
        val dy = by - ay
        val dz = bz - az
        val len = sqrt(dx * dx + dy * dy + dz * dz)
        if (len < 1.3f) return false
        var inside = 0f
        for (c in clouds) {
            val r = c.r
            val ox = ax - c.x
            val oy = ay - c.y - 1.2f
            val oz = az - c.z
            val b = (ox * dx + oy * dy + oz * dz) / len
            val q = b * b - (ox * ox + oy * oy + oz * oz - r * r)
            if (q <= 0f) continue
            val h = sqrt(q)
            inside += (min(len, -b + h) - max(0f, -b - h)).coerceAtLeast(0f)
        }
        return inside > 1.3f
    }

    /** Flaş: gören herkesin gözünü kamaştırır; bakış yönü ve uzaklık etkiyi azaltır. Atan da etkilenir, takım arkadaşları etkilenmez. */
    private fun openFlash(g: Grenade) {
        val y = g.y + 0.25f
        blasts.add(Blast(g.x, g.y, g.z))
        fx.flashPop(g.x, g.y, g.z)
        sounds.flashBang((1f - earDist(g.x, g.z) / 30f).coerceIn(0.2f, 1f))
        botHear(g.x, g.z, g.owner.team)
        if (phase != LIVE) return
        for (f in fighters) {
            if (!f.alive || f !== g.owner && f.team == g.owner.team) continue
            val d = dist(f.x, f.z, g.x, g.z)
            if (d > FLASH_R || !world.clear(g.x, y, g.z, f.x, f.eyeY, f.z) || smoked(g.x, y, g.z, f.x, f.eyeY, f.z)) continue
            val a = abs(angDiff(atan2(g.x - f.x, -(g.z - f.z)), f.yaw))
            val k = (if (a < 0.95f) 1f else if (a < 1.6f) 0.55f else 0.16f) * (1f - 0.6f * d / FLASH_R)
            if (f === player) {
                flashT = max(flashT, 3.8f * k)
                if (k > 0.3f) sounds.earRing(k)
            } else if (k > 0.25f) f.blindT = max(f.blindT, 3.4f * k)
        }
    }

    private fun explode(g: Grenade) {
        blasts.add(Blast(g.x, g.y + 0.1f, g.z))
        val d = earDist(g.x, g.z)
        sounds.explosion((1f - d / 30f).coerceIn(0.25f, 1f))
        shake = max(shake, (1f - d / 14f).coerceIn(0f, 1f))
        val floor = world.groundAt(g.x, g.z, 0.05f, g.y)
        fx.explosion(g.x, g.y + 0.1f, g.z, floor)
        if (g.y - floor < 1.2f) scorches.add(Scorch(g.x, floor, g.z))
        botHear(g.x, g.z, -1)
        if (mode == SURVIVE) for (c in cars) if (!c.wreck && dist(c.x, c.z, g.x, g.z) < 8f && abs(c.y - g.y) < 3f) shock(c, g.x, g.z, 0.62f, 4.8f, g.owner)
        val radius = 5.5f
        for (f in fighters.toList()) {
            if (!f.alive || (phase != LIVE)) continue
            // Takım arkadaşının bombası zarar vermez (kendi bomban verir)
            if (f !== g.owner && f.team == g.owner.team) continue
            val fy = f.y + f.height * 0.5f
            val dx = f.x - g.x
            val dy = fy - g.y
            val dz = f.z - g.z
            val r = sqrt(dx * dx + dy * dy + dz * dz)
            if (r > radius) continue
            var dmg = 115f * (1f - r / radius).let { it * it * 0.6f + it * 0.4f }
            if (!world.clear(g.x, g.y + 0.25f, g.z, f.x, fy, f.z) && !world.clear(g.x, g.y + 0.25f, g.z, f.x, f.y + f.height - 0.1f, f.z)) dmg *= 0.2f
            if (dmg < 1f) continue
            if (f !== player) bleed(f.x, fy, f.z, dx / max(r, 0.1f), 0.3f, dz / max(r, 0.1f), 12)
            if (f === player) { shake = 1f; buzz(220, 255) }
            damage(f, dmg, g.owner, false, true, dx, dz)
        }
    }

    /** Vurulan yerden kan sıçrar: ince pus ve merminin gittiği yöne uçan damlalar. */
    private fun bleed(x: Float, y: Float, z: Float, dx: Float, dy: Float, dz: Float, n: Int) {
        fx.mist(x, y, z, dx, dy, dz, if (n > 6) 1.4f else 1f)
        repeat(n) {
            val s = 1.2f + Random.nextFloat() * 3.2f
            bloods.add(Blood(
                x, y, z,
                dx * s + (Random.nextFloat() - 0.5f) * 1.8f,
                dy * s + Random.nextFloat() * 1.5f,
                dz * s + (Random.nextFloat() - 0.5f) * 1.8f
            ).also { it.size = 0.007f + Random.nextFloat() * 0.009f })
        }
    }

    /** Merminin çıktığı yanda, arkadaki duvara ya da yere saçılan kan. */
    private fun spatter(x: Float, y: Float, z: Float, dx: Float, dy: Float, dz: Float, k: Float) {
        if (Random.nextFloat() > 0.6f * k) return
        val a = dy - 0.18f
        val l = sqrt(dx * dx + a * a + dz * dz)
        if (!world.raycast(x, y, z, dx / l, a / l, dz / l, 2.6f, camHit)) return
        val b = camHit.box
        if (b != null && b.color == 0 && b.mat == Mat.PLAIN) return
        val s = Blood(x + dx / l * camHit.t, y + a / l * camHit.t, z + dz / l * camHit.t, 0f, 0f, 0f)
        s.stuck = true
        s.nx = camHit.nx; s.ny = camHit.ny; s.nz = camHit.nz
        s.tile = if (Random.nextBoolean()) Fx.SPRAY else Fx.SPLAT
        // Saçılma, yerde merminin gittiği yöne uzar
        if (s.ny > 0.7f) s.rot = atan2(-dz, dx) + (Random.nextFloat() - 0.5f) * 0.5f
        s.size = (0.14f + 0.09f * camHit.t * Random.nextFloat() + 0.06f) * k
        s.life = 24f
        bloods.add(s)
    }

    // ================= Paraşüt türü: uçak, gaz, sağlık, yardım sandığı =================

    val lift = Plane(Hava.PLANE_Y, Hava.PLANE_V)
    val cargo = Plane(72f, 27f)
    @Volatile var crate: Crate? = null
    /** Sandığı atacak uçağın hedefi. */
    private var cargoNode = -1
    private var cargoDone = false
    private var supplyT = 0f
    val meds = java.util.concurrent.CopyOnWriteArrayList<Med>()
    /** Oyuncu inmiş sandığın yanında: AÇ düğmesi çıkar. */
    @Volatile var nearCrate = false
    /** Son ölüm gazdan mı? */
    var diedInGas = false
    /** Oyuncunun gazın içinde olduğu derinlik (metre, dışarıda 0). */
    @Volatile var gasIn = 0f
    /** Alınan / kullanılan malzemenin kısa yazısı. */
    @Volatile var medNote = ""
    @Volatile var medNoteT = 0f
    private var camR = 0f
    private var camUp = 0f
    private var canopySound = 0f
    private var windSound = 0f

    private fun shore(f: Fighter) {
        val dx = f.x - world.cx
        val dz = f.z - world.cz
        val r = sqrt(dx * dx + dz * dz)
        val far = world.shoreR(dx, dz)
        if (r <= far) return
        f.x = world.cx + dx / r * far
        f.z = world.cz + dz / r * far
    }

    private fun clearDrop() {
        lift.on = false
        cargo.on = false
        crate?.box?.let { world.put(it, false) }
        crate = null
        world.shut = -1
        clearSurvive()
        meds.clear()
        nearCrate = false
        gasIn = 0f
        medNoteT = 0f
        marks[3].show = false
        marks[4].show = false
    }

    /** Paraşüt adasındaki evlerin içi: pencerelerin iç yanındaki boş yerler. */
    private val indoorSpots: List<FloatArray> by lazy {
        val l = ArrayList<FloatArray>()
        for (g in world.gaps) for (s in floatArrayOf(-1.15f, 1.15f)) {
            val x = if (g.alongZ) g.x + s else g.x
            val z = if (g.alongZ) g.z else g.z + s
            if (world.openSky(x, z, 0.3f) || world.blocked(x, z, 0.35f, 0.15f, 1f)) continue
            if (l.none { dist(it[0], it[1], x, z) < 1.6f }) l.add(floatArrayOf(x, z))
        }
        l
    }
    private var houseT = 0f
    /** Deneme için: paraşütte herkes HM-9 ve Kartal ile iner. */
    var sameKit = false

    /** Evlere silah koyar; alınanın yerine bir süre sonra yenisi gelir. */
    private fun stockHouses(first: Boolean) {
        val p = indoorSpots
        for (i in p.indices) {
            if (!first && (drops.any { it.house && dist(it.x, it.z, p[i][0], p[i][1]) < 1.2f } || fighters.any { it.alive && dist(it.x, it.z, p[i][0], p[i][1]) < 14f })) continue
            val w = Weapons.byId(HOUSE_GUNS[(i + Random.nextInt(3)) % HOUSE_GUNS.size])!!
            val d = Drop(w, p[i][0], 0.06f, p[i][1], Random.nextFloat() * 360f, w.mag, w.mag * 2)
            d.y = world.groundAt(d.x, d.z, 0.05f, 0.3f)
            d.side = if (Random.nextBoolean()) 88f else -88f
            d.roll = d.side
            d.rest = true
            d.house = true
            d.optic = Weapons.stockOptic(w)
            drops.add(d)
        }
    }

    /** Herkese denk bir takım: yakın için seri bir silah, uzak için keskin nişancı, bir el bombası ve sağlık malzemesi. */
    private fun kit(f: Fighter) {
        f.sidearm = Weapons.byId(if (sameKit) 1 else KIT_NEAR.random())
        f.primary = Weapons.byId(if (sameKit) 4 else KIT_FAR.random())
        f.refill()
        f.slot = 0
        f.nades.fill(0)
        f.grenades = 1
        for (k in 0..2) f.meds[k] = Hava.MED_START[k]
        wear(f, true, 1)
        wear(f, false, 1)
        f.bag = 1
        for (s in 0..1) {
            // Ölünce takılı dürbünler kaybolmaz, çantaya döner
            if (f === player && f.fit[s] >= 0 && optics[f.fit[s]] < 2) optics[f.fit[s]]++
            f.fit[s] = Weapons.stockOptic(if (s == 1) f.primary!! else f.side)
        }
    }

    private fun startDrop() {
        if (mode == DROP && nm != 2) { stockHouses(true); houseT = 45f }
        lift.speed = world.planeV
        lift.y = world.planeY
        lift.launch(world.cx, world.cz, Random.nextFloat() * 6.2832f, world.edge + 8f, world.edge + 160f)
        val taken = ArrayList<FloatArray>()
        for (f in fighters) {
            place(f, lift.x, lift.z, lift.yaw)
            f.y = lift.y
            f.air = Hava.IN_PLANE
            f.openAt = Hava.OPEN_AT + (if (f === player) 0f else Random.nextFloat() * 14f - 7f)
            f.protT = 1f
            if (mode == SURVIVE) bare(f) else kit(f)
            val s = f.ai ?: continue
            freshBrain(f)
            // Botlar adanın her yanına dağılır
            var best = world.nodes[0]
            var bs = -1e9f
            repeat(if (mode == SURVIVE) 40 else 24) {
                val n = if (mode == SURVIVE) landSpot() else world.nodes[Random.nextInt(world.nodes.size)]
                if (!world.openSky(n[0], n[1], 0.8f)) return@repeat
                // Herkes ayrı bir köye, eve iner; kimse kimsenin dibine düşmez
                val room = if (mode == SURVIVE) 150f else 30f
                val near = taken.minOfOrNull { dist(it[0], it[1], n[0], n[1]) } ?: room
                val sc = min(near, room) + Random.nextFloat() * (if (mode == SURVIVE) 25f else 8f)
                if (sc > bs) { bs = sc; best = n }
            }
            taken.add(best)
            s.dropX = best[0]
            s.dropZ = best[1]
        }
        player.pitch = -0.5f
        camR = 0f
        input.aim = false
        // Malzemelerin yerini odayı kuran seçer
        if (mode == DROP && nm != 2) repeat(Hava.MED_SPOTS) { i -> meds.add(Med(if (i % 8 < 4) Hava.BANDAGE else if (i % 8 < 7) Hava.PAIN else Hava.KIT, 0f, 0f, 0f).also { moveMed(it) }) }
        if (mode == DROP && nm != 2) for (k in Hava.OPTIC_SPOTS) meds.add(Med(k, 0f, 0f, 0f).also { moveMed(it) })
        optics.fill(0)
        if (mode == DROP) { optics[0] = 1; optics[1] = 1 }
        if (mode == DROP && nm != 2) for (k in Hava.GEAR_SPOTS) meds.add(Med(k, 0f, 0f, 0f).also { moveMed(it) })
        supplyT = if (mode == SURVIVE) 105f else 58f
        if (mode == SURVIVE) startSurvive()
        phase = LIVE
        phaseT = roundTime
        buyOpen = false
        tpReset()
        showMsg(if (mode == SURVIVE) "İstediğin yerin üstünde ATLA!  •  Silahını evlerde bul" else "İstediğin yerin üstünde ATLA!  •  İlk ${Hava.GOAL} öldürme kazanır")
    }

    /** Ölen, boş bir yerin üstünden paraşütle yeniden iner. */
    private fun redrop(f: Fighter) {
        val sp = freeSpot(fighters.filter { it !== f && it.alive && it.air == 0 })
        var x = sp[0]
        var z = sp[1]
        val a = Random.nextFloat() * 6.2832f
        x += sin(a) * 12f
        z -= cos(a) * 12f
        // Yön verilmese bile gazın içine inilmesin
        val rr = dist(x, z, Hava.CX, Hava.CZ)
        if (rr > Hava.EJECT_R) {
            x = Hava.CX + (x - Hava.CX) / rr * Hava.EJECT_R
            z = Hava.CZ + (z - Hava.CZ) / rr * Hava.EJECT_R
        }
        place(f, x, z, atan2(sp[0] - x, -(sp[1] - z)))
        shore(f)
        f.y = 74f
        f.vy = -8f
        f.air = Hava.FALLING
        f.openAt = 42f
        f.protT = 1f
        kit(f)
        f.seenT = 0f
        f.clip = ""
        if (f === player) { resetPlayerState(); f.pitch = -0.5f; camR = 6f }
        else {
            freshBrain(f)
            f.ai?.dropX = sp[0]
            f.ai?.dropZ = sp[1]
        }
    }

    /** Uçaktaysa atlar, düşüyorsa paraşütü açar. */
    private fun leap(f: Fighter) {
        if (f.air == Hava.IN_PLANE) {
            if (dist(f.x, f.z, world.cx, world.cz) > world.jumpR + 3f) { if (f === player) showMsg("Adanın üstüne gelince atlayabilirsin"); return }
            f.air = Hava.FALLING
            f.vx = lift.dx * 6f
            f.vz = lift.dz * 6f
            f.vy = 0f
            f.airYaw = lift.yaw
            f.leanVF = 160f
            if (f === player) { canopySound = 0f; sounds.wind(0.8f); windSound = 0.7f; showMsg("İleri it: göğe bak uzağa süzül, yere bak dik dal") }
        } else if (f.air == Hava.FALLING) openChute(f)
    }

    private fun openChute(f: Fighter) {
        f.air = Hava.CHUTE
        f.open = 0f
        // Bezin dolmasıyla gövde öne savrulur, sonra sarkaç gibi oturur
        f.leanVF -= 95f
        f.tilt = 80f
        f.tiltV = -60f
        f.leanVR += (Random.nextFloat() - 0.5f) * 90f
        val v = if (f === player) 1f else 0.7f * (1f - earDist(f.x, f.z) / 40f)
        if (v > 0.03f) sounds.chute(v)
        if (f === player) { shake = max(shake, 0.7f); buzz(120, 190) }
    }

    /** Havadaki hareket: (wx, wz) istenen yön, boyu en çok 1. dive: düşüşte baş aşağı dik dalış, paraşütte ileri yüklenme (0..1), brake: frenleme. */
    private fun airMove(f: Fighter, wx: Float, wz: Float, dt: Float, dive: Float = 0f, brake: Float = 0f, glide: Float = 0f) {
        if (f.air == Hava.IN_PLANE) {
            f.x = lift.x
            f.z = lift.z
            f.y = lift.y - 0.6f
            f.vx = 0f
            f.vz = 0f
            // Adanın öbür kenarına gelindi: hâlâ uçakta olan atılır
            if (lift.run > world.ejectR || !lift.on) { leap(f); if (f === player) showMsg("Süre bitti, uçaktan atıldın!") }
            return
        }
        val chute = f.air == Hava.CHUTE
        f.glide += ((if (chute) 0f else glide) - f.glide) * min(1f, 2.6f * dt)
        // Göğe bakıp ileri yüklenen düz uzanır: yavaş düşer, çok uzağa gider (büyük haritada daha da hızlı)
        val top = if (chute) 9.5f else 15f + (if (mode == SURVIVE) Hava.GLIDE_FAR else Hava.GLIDE_V) * f.glide
        val k = min(1f, (if (chute) 1.7f else 1.5f + 1.5f * dive) * dt)
        f.vx += (wx * top - f.vx) * k
        f.vz += (wz * top - f.vz) * k
        if (chute) {
            f.open = min(1f, f.open + dt / Hava.FILL_T)
            f.dive += (dive - f.dive) * min(1f, 3f * dt)
            f.brake += (brake - f.brake) * min(1f, 4f * dt)
            // Bez doldukça frenler; ileri yüklenince ve keskin dönüşte biraz daha çabuk iner, yere yaklaşınca yavaşlar
            val more = Hava.PUSH_V * f.dive + Hava.TURN_V * min(1f, abs(f.yawV) / 1.2f)
            val sink = Hava.SINK_V + min(more, max(0f, f.low - 3f) * 0.9f) - 1.3f * f.brake
            f.vy += (-sink - f.vy) * min(1f, (0.35f + 3.6f * f.open * f.open) * dt)
        } else {
            // Baş aşağı dalışta hava direnci azalır; doğrulunca yeniden yavaşlar
            f.dive += (dive - f.dive) * min(1f, 3.2f * dt)
            val end = Hava.FALL_V + Hava.DIVE_V * f.dive - Hava.GLIDE_UP * f.glide
            f.vy = if (f.vy < -end) f.vy + (-end - f.vy) * min(1f, 1.6f * dt) else max(-end, f.vy - 9.8f * dt)
        }
        lean(f, chute, top, dt)
        val nx = f.x + f.vx * dt
        if (!world.blocked(nx, f.z, R, f.y, f.y + 1.8f)) f.x = nx else f.vx = 0f
        val nz = f.z + f.vz * dt
        if (!world.blocked(f.x, nz, R, f.y, f.y + 1.8f)) f.z = nz else f.vz = 0f
        shore(f)
        val g = world.landAt(f.x, f.z, R, f.y)
        f.low = f.y - g
        f.y += f.vy * dt
        if (!chute && f.y - g < f.openAt) openChute(f)
        if (f.y <= g) { f.y = g; land(f) }
    }

    /** Gidilen yöne dönme ve yatma: paraşüt gidilen yana devrilir, gövde altında sarkaç gibi salınarak izler. */
    private fun lean(f: Fighter, chute: Boolean, top: Float, dt: Float) {
        val s0 = (f.vx * cos(f.yaw) + f.vz * sin(f.yaw)) / top
        val rate: Float
        if (chute) {
            // İpi çekilen yana ağır ağır girer, döndükçe hızlanır; bırakınca savrularak doğrulur
            val turnTo = f.yaw + f.steer * 1.35f
            f.yawV += ((angDiff(turnTo, f.airYaw) * 1.7f).coerceIn(-1.5f, 1.5f) * f.open - f.yawV) * min(1f, 4.5f * dt)
            f.airYaw += f.yawV * dt
            rate = f.yawV
        } else {
            val old = f.airYaw
            f.airYaw += angDiff(f.yaw + s0.coerceIn(-1f, 1f) * 0.55f * (1f - f.dive), f.airYaw) * min(1f, dt * 3.5f)
            rate = angDiff(f.airYaw, old) / max(dt, 1e-4f)
        }
        val fw = (f.vx * sin(f.airYaw) - f.vz * cos(f.airYaw)) / top
        val rt = (f.vx * cos(f.airYaw) + f.vz * sin(f.airYaw)) / top
        val tf = if (chute) fw * 5f + f.dive * 9f - f.brake * 12f else (if (fw > 0f) fw * (30f - 16f * f.glide) else fw * 26f) * (1f - f.dive)
        val tr = if (chute) rt * 6f + rate * 23f + f.steer * 9f else (rt * 34f + rate * 10f) * (1f - 0.7f * f.dive)
        val w = if (chute) 2.6f else 4.5f
        val z = if (chute) 0.45f else 0.7f
        val h = min(dt, 0.05f)
        f.leanVF += ((tf - f.leanF) * w * w - 2f * z * w * f.leanVF) * h
        f.leanVR += ((tr.coerceIn(-42f, 42f) - f.leanR) * w * w - 2f * z * w * f.leanVR) * h
        if (chute) {
            // Süzülürken öne uzanır, dönerken savrulup biraz dikleşir; açılışta yüzükoyundan aşağı savrulur, inerken ayakları öne alır
            val lie = (58f + 8f * f.dive) * (1f - 0.55f * f.brake) * (1f - 0.35f * min(1f, abs(f.yawV) / 1.2f)) * ((f.open - 0.62f) / 0.38f).coerceIn(0f, 1f)
            val want = if (f.low < 6f) 0f else lie
            f.tiltV += ((want - f.tilt) * 11f - 3.6f * f.tiltV) * h
            f.tilt = (f.tilt + f.tiltV * h).coerceIn(-35f, 85f)
        }
        f.leanF = (f.leanF + f.leanVF * h).coerceIn(-48f, 48f)
        f.leanR = (f.leanR + f.leanVR * h).coerceIn(-48f, 48f)
    }

    /** Yere değdikten sonra: iki adımlık hızla çöker, toparlanıp silahına davranır; kamera göze iner. */
    private fun landing(p: Fighter, dt: Float) {
        input.fire = false
        input.aim = false
        aiming = false
        triggerHeld = true
        move(p, 0f, 0f, dt, 1f)
        p.landT = max(0f, p.landT - dt)
        if (p.landT > 0f) return
        // Göze dönünce hâlâ biraz çömelik: doğrularak kalkar
        p.crouch = 0.75f
        p.cooldown = 0f
        tpReset()
        if (!tpOut) p.clip = ""
    }

    /** Büyük haritada dokunulan yer: ekranda uzaklığıyla görünür. */
    private fun setMark(x: Float, z: Float) {
        val m = marks[4]
        m.x = x.coerceIn(2f, world.W - 2f)
        m.z = z.coerceIn(2f, world.D - 2f)
        m.y = 2.6f
        m.show = true
        sounds.click(0.8f)
    }

    private fun land(f: Fighter) {
        val hard = min(1f, -f.vy / 7f)
        f.air = Hava.GROUND
        f.landT = Hava.LAND_T
        // Silahlar sırtındadır: doğrulunca çeker ve kurar
        f.held = Weapons.fist
        f.vy = 0f
        f.vx *= 0.55f
        f.vz *= 0.55f
        f.onGround = true
        f.protT = Hava.LAND_PROTECT
        f.clip = ""
        // Gövdenin sığmadığı yere indiyse en yakın boşluğa
        if (world.blocked(f.x, f.z, R, f.y, f.y + 1.75f)) unstick(f)
        val v = if (f === player) 0.5f else 0.4f * (1f - earDist(f.x, f.z) / 20f)
        if (v > 0.03f) { sounds.step(v); sounds.thud(v * 1.8f) }
        // Ayakların kaldırdığı toz: çevreye yayılan halka
        for (i in 0 until (if (f === player) 9 else 5)) {
            val a = i * 0.698f
            fx.chip(f.x + sin(a) * 0.35f, f.y + 0.05f, f.z + cos(a) * 0.35f, sin(a) * 0.7f, 0.5f, cos(a) * 0.7f, 0)
        }
        if (f === player) {
            f.pitch = f.pitch.coerceIn(-0.12f, 0.3f)
            triggerHeld = true
            input.aim = false
            input.crouch = false
            input.prone = false
            f.cooldown = 0.5f
            f.pumping = false
            shake = max(shake, 0.35f + 0.35f * hard)
            buzz(90, 210)
        } else {
            freshBrain(f)
            f.ai!!.nadeT = 8f + Random.nextFloat() * 6f
            botPickPatrol(f)
        }
    }

    private fun unstick(f: Fighter) {
        for (r in 1..12) for (i in 0 until 12) {
            val a = i * 0.5236f + r
            val x = f.x + sin(a) * r * 0.35f
            val z = f.z + cos(a) * r * 0.35f
            if (world.isle && dist(x, z, world.cx, world.cz) > world.shoreR(x - world.cx, z - world.cz) || world.blocked(x, z, R + 0.03f, f.y, f.y + 1.75f)) continue
            f.x = x
            f.z = z
            return
        }
    }

    private fun airPlayer(dt: Float) {
        val p = player
        val mx = input.moveX
        val my = input.moveY
        val fx0 = sin(p.yaw)
        val fz0 = -cos(p.yaw)
        if (p.air == Hava.CHUTE) {
            // Hep baktığı yöne süzülür; ileri: hızlanır, geri: frenler; sağ/sol: o yanın ipini çeker, paraşüt yatarak döner
            val push = (-my).coerceIn(0f, 1f)
            val brake = my.coerceIn(0f, 1f)
            p.steer += (mx * (1f - 0.35f * brake) - p.steer) * min(1f, 5f * dt)
            val fw = (0.80f + 0.25f * push) * (1f - 0.92f * brake) * min(1f, p.open * 1.4f)
            var wx = sin(p.airYaw) * fw + cos(p.yaw) * mx * 0.16f
            var wz = -cos(p.airYaw) * fw + sin(p.yaw) * mx * 0.16f
            // Yön verilmezse paraşüt gazın içine süzülmez: adanın kenarında dışa giden hız kesilir, kenar boyunca döner
            if (abs(mx) < 0.1f) {
                val ex = p.x - world.cx
                val ez = p.z - world.cz
                val er = max(0.1f, sqrt(ex * ex + ez * ez))
                val go = (wx * ex + wz * ez) / er
                val k = ((er - (world.ejectR - 10f)) / 10f).coerceIn(0f, 1f)
                if (go > 0f) { wx -= ex / er * go * k; wz -= ez / er * go * k }
                if (er > world.ejectR + 2f) { val b = min(0.6f, (er - world.ejectR - 2f) * 0.12f); wx -= ex / er * b; wz -= ez / er * b }
            }
            airMove(p, wx, wz, dt, push, brake)
        } else {
            // Tam aşağı bakıp ileri basınca baş aşağı, dimdik dalar: yana gitmez, çok daha hızlı düşer
            val dive = (-my).coerceIn(0f, 1f) * ((-p.pitch - 0.85f) / 0.35f).coerceIn(0f, 1f)
            val go = 1f - dive
            // Bakış ufka ve göğe kalktıkça gövde düzleşir, var gücüyle ileri gider
            val glide = (-my).coerceIn(0f, 1f) * ((p.pitch + 0.40f) / 0.45f).coerceIn(0f, 1f)
            airMove(p, (cos(p.yaw) * mx - fx0 * my) * go, (sin(p.yaw) * mx - fz0 * my) * go, dt, dive, 0f, glide)
        }
        input.fire = false
        input.aim = false
        aiming = false
        // Açık paraşütte gergin bezin çırpınması
        canopySound -= dt
        if (p.air == Hava.CHUTE && canopySound <= 0f && p.open > 0.6f) {
            canopySound = 1.25f
            sounds.canopy(0.34f + 0.4f * max(p.dive * 0.8f, min(1f, abs(p.yawV)) * 0.8f))
        }
        windSound -= dt
        if (p.air != Hava.IN_PLANE && p.air != Hava.GROUND && windSound <= 0f) {
            windSound = 0.75f
            sounds.wind(if (p.air == Hava.FALLING) 0.35f + min(0.65f, sqrt(p.vy * p.vy + p.vx * p.vx + p.vz * p.vz) / 40f) else 0.2f + 0.35f * max(1f - p.open, max(p.dive * 0.5f, min(1f, abs(p.yawV)) * 0.6f)))
        }
    }

    /** Havadayken kamera dışarıdadır; parmakla çevresinde döner. */
    private fun airCam(dt: Float) {
        val p = player
        spec = p
        specInside = false
        val down = p.air == Hava.GROUND
        // İnişin sonunda kamera omuzdan göze süzülür
        val close = if (down && !thirdPerson) (1f - p.landT / 0.38f).coerceIn(0f, 1f) else 0f
        val want = if (down) 3.6f * (1f - close) else if (p.air == Hava.IN_PLANE) 25f else if (p.air == Hava.CHUTE) 9.5f else 5.5f
        camR = if (camR == 0f) want else camR + (want - camR) * min(1f, dt * (if (down) 5f + 12f * close else 2.6f))
        // Göğe bakarken kamera askerin altına inmez: arkasında ve biraz üstünde kalır, ileri uçuşu görünür
        val up = if (p.air == Hava.FALLING) max(0f, p.pitch + 0.16f) else 0f
        val view = p.pitch - up * 0.85f
        val cp = cos(view)
        val dx = sin(p.yaw) * cp
        val dy = sin(view)
        val dz = -cos(p.yaw) * cp
        val wy = if (p.air == Hava.IN_PLANE) -4f else if (p.air == Hava.CHUTE) 2.3f else if (down) 1.15f + 0.4f * close else 0.9f
        camUp = if (camUp == 0f || p.air == Hava.IN_PLANE) wy else camUp + (wy - camUp) * min(1f, dt * 5f)
        val ty = p.y + camUp
        val bp = p.pitch - up
        val bx = sin(p.yaw) * cos(bp); val by = sin(bp); val bz = -cos(p.yaw) * cos(bp)
        world.raycast(p.x, ty, p.z, -bx, -by, -bz, camR + 0.3f, camHit)
        val d = max(if (down) 0.02f else 0.5f, (if (camHit.hit) camHit.t else camR + 0.3f) - 0.3f)
        specInside = down && d < 0.9f
        camX = p.x - bx * d
        camY = max(0.35f, ty - by * d)
        camZ = p.z - bz * d
        camDX = dx
        camDY = dy
        camDZ = dz
    }

    // ---- Sağlık malzemesi ----

    private fun startHeal(f: Fighter, k: Int) {
        if (!hava || phase != LIVE || !f.alive || f.air > 0 || f.car != null || f.healT > 0f || f === player && windT >= 0f) return
        val note = when {
            f.meds[k] <= 0 -> Hava.MED_NAMES[k] + " kalmadı"
            f.hp >= 100f -> "Canın dolu"
            k == Hava.PAIN && f.regen > 0f -> "Ağrı kesici hâlâ etkili"
            else -> ""
        }
        if (note.isNotEmpty()) { if (f === player) noteMed(note); return }
        if (f === player) { cancelNade(); aiming = false; input.aim = false; triggerHeld = true }
        f.reloadT = 0f
        f.healKind = k
        f.healT = Hava.MED_TIME[k]
    }

    private fun healVol(f: Fighter) = if (f === player) 0.8f else 0.35f * (1f - earDist(f.x, f.z) / 9f)

    private fun stopHeal(f: Fighter) {
        // Silahını yeniden eline alır
        if (f.healT > -1f && f.healKind >= 0 && f.alive && f.held === f.weapon && f.drawT < 0f) { f.oldGun = null; f.rack = false; swapTimes(f); f.drawT = f.outT; f.cooldown = max(f.cooldown, f.inT - f.outT) }
        f.healKind = -1
        f.healT = 0f
    }

    private fun noteMed(s: String) {
        medNote = s
        medNoteT = 1.8f
    }

    private fun tickHeal(f: Fighter, dt: Float) {
        if (f.regen > 0f) {
            val a = min(f.regen, Hava.REGEN_V * dt)
            f.regen -= a
            f.hp = min(100f, f.hp + a)
            if (f.hp >= 100f) f.regen = 0f
        }
        if (f.healT <= 0f) return
        // Her el hareketinin sesi tam o anda çıkar; bırakılınca gerisi hiç duyulmaz
        val kind = f.healKind
        if (kind in 0..2) {
            val len = Hava.MED_TIME[kind]
            val a = (len - f.healT - Hava.HEAL_PUT) / (len - Hava.HEAL_PUT)
            val b = (len - f.healT + dt - Hava.HEAL_PUT) / (len - Hava.HEAL_PUT)
            val at = HEAL_AT[kind]
            for (i in at.indices) if (a < at[i] && b >= at[i]) { val v = healVol(f); if (v > 0.03f) sounds.heal(kind, i, v) }
        }
        f.healT -= dt
        if (f.net) { f.healT = max(0.02f, f.healT); return }
        if (f.healT > 0f) return
        val k = f.healKind
        stopHeal(f)
        if (k !in 0..2 || f.meds[k] <= 0) return
        f.meds[k]--
        if (nm == 2) net.send(Net.pack(Net.HEALED) { it.writeByte(k) })
        cured(f, k)
    }

    private fun cured(f: Fighter, k: Int) {
        when (k) {
            Hava.PAIN -> f.regen = Hava.REGEN
            Hava.BANDAGE -> f.hp = min(100f, f.hp + Hava.BANDAGE_HP)
            else -> { f.hp = 100f; f.regen = 0f }
        }
        f.helpSaid = false
        if (f === player) { noteMed(when (k) { Hava.PAIN -> "Canın yavaş yavaş dolacak"; Hava.BANDAGE -> "+${Hava.BANDAGE_HP.toInt()} can"; else -> "Can tamamen doldu" }); buzz(30, 90) }
    }

    private fun moveMed(m: Med) {
        repeat(30) {
            val n = world.nodes[Random.nextInt(world.nodes.size)]
            if (meds.any { it !== m && dist(it.x, it.z, n[0], n[1]) < 8f }) return@repeat
            m.x = n[0]
            m.z = n[1]
            m.y = world.groundAt(n[0], n[1], 0.1f, 0.2f)
            return
        }
    }

    /** Ölenin üstünden bir malzeme düşer. */
    private fun medFrom(f: Fighter) {
        if (nm == 2) return
        val k = if (Random.nextFloat() < 0.15f) Hava.KIT else if (Random.nextFloat() < 0.6f) Hava.BANDAGE else Hava.PAIN
        val a = Random.nextFloat() * 6.2832f
        val x = f.x + sin(a) * 0.8f
        val z = f.z + cos(a) * 0.8f
        val free = !world.blocked(x, z, 0.2f, f.y, f.y + 0.5f)
        meds.add(Med(k, if (free) x else f.x, world.groundAt(if (free) x else f.x, if (free) z else f.z, 0.1f, f.y), if (free) z else f.z, true))
    }

    private fun getMed(f: Fighter, k: Int) {
        val gear = k >= Hava.GEAR
        if (k >= Hava.OPTIC) { if (f === player && optics[k - Hava.OPTIC] < 2) optics[k - Hava.OPTIC]++ }
        else if (Hava.bagKind(k)) f.bag = Hava.gearLevel(k)
        else if (gear) wear(f, Hava.helmetKind(k), Hava.gearLevel(k)) else f.meds[k]++
        if (f === player) {
            noteMed(if (k >= Hava.OPTIC) "${Weapons.ZOOM[k - Hava.OPTIC]}x dürbün alındı  •  çantadan tak" else if (Hava.bagKind(k)) "${Hava.gearLevel(k)}. seviye çanta: daha çok malzeme taşırsın" else if (gear) "${Hava.gearLevel(k)}. seviye ${if (Hava.helmetKind(k)) "kask" else "yelek"} takıldı" else "+1 " + Hava.MED_NAMES[k])
            if (gear) sounds.slideForward(0.7f) else sounds.magIn(1.35f)
            buzz(18, 80)
        }
    }

    private fun updateMeds(dt: Float) {
        if (nm == 2 || mode == SURVIVE) return
        for (m in meds) {
            if (m.once) { m.life -= dt; if (m.life <= 0f) { meds.remove(m); continue } }
            if (m.wait > 0f) { m.wait -= dt; if (m.wait <= 0f) moveMed(m); continue }
            for (f in fighters) {
                if (!f.alive || f.air > 0 || !wants(f, m.kind) || abs(f.y - m.y) > 1.2f || dist(f.x, f.z, m.x, m.z) > Hava.MED_R) continue
                getMed(f, m.kind)
                if (nm == 1) net.send(Net.pack(Net.PICKUP) { it.writeByte(f.nid); it.writeByte(m.kind) })
                if (m.once) meds.remove(m) else m.wait = Hava.MED_WAIT
                break
            }
        }
    }

    // ---- Gaz ----

    private fun updateGas(f: Fighter, dt: Float) {
        val deep = if (f.alive && f.air == 0) dist(f.x, f.z, zone.x, zone.z) - zone.r else 0f
        if (f === player) gasIn = max(0f, deep)
        if (deep <= 0f) { f.gasT = 0f; return }
        if (f.gasT == 0f && f === player) showMsg(if (mode == SURVIVE) "ALANIN DIŞINDASIN! Gücün azalıyor, içeri gir" else "ZEHİRLİ GAZ! Adanın içine dön")
        val before = f.gasT.toInt()
        f.gasT += dt
        // Her saniye biraz can gider; derine gittikçe ve kaldıkça artar
        if (f.gasT.toInt() == before) return
        if (mode == SURVIVE) { damage(f, zone.hurt, f, false, gas = true); return }
        damage(f, 3f + min(5f, deep * 0.6f) + min(6f, f.gasT * 0.35f), f, false, gas = true)
    }

    // ---- Yardım sandığı ----

    private fun updateHava(dt: Float) {
        lift.update(dt)
        cargo.update(dt)
        planeSound(lift, dt)
        planeSound(cargo, dt)
        if (medNoteT > 0f) medNoteT -= dt
        // İşaretlenen yere varınca işaret kalkar
        if (marks[4].show && player.alive && player.air == 0 && dist(player.x, player.z, marks[4].x, marks[4].z) < 3.5f) marks[4].show = false
        for (f in fighters) {
            if (f.air == 0 && f.open > 0f) f.open = max(0f, f.open - dt / 1.7f)
            if (f.air > 0) f.protT = max(f.protT, 0.5f)
            updateGas(f, dt)
            if (f.alive) tickHeal(f, dt)
        }
        updateMeds(dt)
        updateCrate(dt)
    }

    private fun planeSound(a: Plane, dt: Float) {
        if (!a.on) return
        a.soundT -= dt
        if (a.soundT > 0f) return
        a.soundT = 0.8f
        val s = spec
        val ex = if (s != null) s.x else player.x
        val ez = if (s != null) s.z else player.z
        val ey = if (s != null) s.y else player.y
        val d = sqrt((a.x - ex) * (a.x - ex) + (a.z - ez) * (a.z - ez) + (a.y - ey) * (a.y - ey))
        val v = (1f - d / 300f).coerceIn(0f, 1f) * 0.6f
        if (v > 0.03f) sounds.plane(v)
    }

    private fun updateCrate(dt: Float) {
        val c = crate
        if (c == null) {
            nearCrate = false
            if (!cargo.on) {
                supplyT -= dt
                if (supplyT <= 0f && phaseT > 25f && nm != 2) callCargo()
            } else if (!cargoDone && cargo.run >= 0f) {
                cargoDone = true
                val n = world.nodes[cargoNode]
                crate = Crate(n[0], n[1], world.groundAt(n[0], n[1], 0.3f, 0.2f), cargo.y - 4f, cargoNode)
                showMsg("Yardım sandığı atıldı! Dumanı takip et")
            }
            return
        }
        c.sway += dt
        c.puffT -= dt
        if (c.puffT <= 0f) { c.puffT = 0.22f; fx.signal(c.x, c.y + (if (c.landed) Crate.TALL else 0f), c.z, c.landed) }
        val m = marks[3]
        m.show = !c.opened
        m.x = c.x
        m.y = c.y + 2.2f
        m.z = c.z
        if (!c.landed) {
            c.y -= Crate.FALL * dt
            if (c.y <= c.floor) landCrate(c)
            return
        }
        c.chute = max(0f, c.chute - dt / 1.2f)
        c.life -= dt
        val p = player
        nearCrate = !c.opened && p.alive && p.air == 0 && dist(p.x, p.z, c.x, c.z) < Hava.OPEN_R && abs(p.y - c.y) < 1.5f
        if (c.life > 0f) return
        c.box?.let { world.put(it, false) }
        world.shut = -1
        m.show = false
        nearCrate = false
        crate = null
        supplyT = (if (mode == SURVIVE) 70f else 48f) + Random.nextFloat() * 14f
    }

    private fun callCargo() {
        // Üstü açık, çevresi boş ve adanın ortasına yakın bir yer
        var pickN = -1
        var bs = -1e9f
        repeat(60) {
            val i = Random.nextInt(world.nodes.size)
            val n = world.nodes[i]
            if ((if (mode == SURVIVE) dist(n[0], n[1], zone.nx, zone.nz) > min(zone.nr * 0.8f, 150f) else dist(n[0], n[1], Hava.CX, Hava.CZ) > 46f) || !world.openSky(n[0], n[1], 1.7f)) return@repeat
            val sc = Random.nextFloat()
            if (sc > bs) { bs = sc; pickN = i }
        }
        if (pickN < 0) { supplyT = 5f; return }
        sendCargo(pickN, Random.nextFloat() * 6.2832f)
    }

    private fun sendCargo(node: Int, angle: Float) {
        if (nm == 1) net.send(Net.pack(Net.CARGO) { it.writeShort(node); it.writeFloat(angle) })
        cargoNode = node
        cargoDone = false
        val n = world.nodes[node]
        if (mode == SURVIVE) cargo.launch(n[0], n[1], angle, 260f, 320f) else cargo.launch(n[0], n[1], angle, 150f, 190f)
        showMsg("Yardım uçağı geliyor!")
    }

    private fun landCrate(c: Crate) {
        c.y = c.floor
        c.landed = true
        val h = Crate.HALF
        val b = Box(c.x - h, c.floor, c.z - h, c.x + h, c.floor + Crate.TALL, c.z + h, 0, Mat.WOOD)
        c.box = b
        world.put(b, true)
        world.shut = c.node
        // Altında kalan kenara çekilir
        for (f in fighters) if (f.alive && f.air == 0 && f.y < c.floor + 1f && world.blocked(f.x, f.z, R, f.y, f.y + f.height)) unstick(f)
        val v = 1f - earDist(c.x, c.z) / 45f
        if (v > 0.03f) sounds.crate(v)
        for (i in 0..5) { val a = i * 1.047f; fx.chip(c.x + sin(a) * 0.8f, c.floor + 0.05f, c.z + cos(a) * 0.8f, sin(a) * 0.6f, 0.6f, cos(a) * 0.6f, 0) }
        // Yakındaki birkaç bot peşine düşer
        for (f in fighters.filter { it.ai != null && it.alive && it.air == 0 && it.ai!!.state != B_FIGHT && !(it.strict && it.melee) && dist(it.x, it.z, c.x, c.z) < 70f }.sortedBy { dist(it.x, it.z, c.x, c.z) }.take(3)) {
            f.ai!!.holdT = 0f
            f.ai!!.state = B_PATROL
            botGoTo(f, c.x, c.z)
        }
    }

    /** Sandıktan altın silah ve sağlık malzemesi çıkar; silah eldekinin yerine geçer. */
    private fun openCrate(f: Fighter, given: Weapon? = null) {
        val c = crate ?: return
        if (c.opened || phase != LIVE || given == null && (!c.landed || !f.alive)) return
        if (nm == 2 && given == null) { net.send(Net.pack(Net.CRATE_REQ)); return }
        c.opened = true
        c.life = 9f
        nearCrate = false
        if (f === player) cancelNade()
        val s = if (f.strict) (if (f.primary == null) 1 else if (f.sidearm == null) 0 else if (f.slot == 0) 0 else 1) else if (f.slot == 1) 1 else 0
        val w = given ?: Weapons.gold.filter { it !== f.primary && it !== f.side }.random()
        if (nm == 1) net.send(Net.pack(Net.CRATE) { it.writeByte(f.nid); it.writeByte(NetState.code(w)) })
        dropGun(f, 0f, 0f, s)
        f.give(w, s)
        f.reloadT = 0f
        f.reloadStage = 0
        f.shellPend = false
        f.pumping = false
        f.cooldown = 0.5f
        stopHeal(f)
        f.bag = 3
        if (f.strict) { val c = Hayatta.cal(w); f.ammo[c] = min(Hayatta.room(c, 3), f.ammo[c] + w.mag * 3); f.sync() }
        f.fit[s] = if (w.id == 9) 4 else Weapons.stockOptic(w)
        if (f === player && optics[5] < 2) optics[5]++
        f.meds[Hava.KIT] = min(Hava.medMax(Hava.KIT, 3), f.meds[Hava.KIT] + 1)
        f.meds[Hava.BANDAGE] = min(Hava.medMax(Hava.BANDAGE, 3), f.meds[Hava.BANDAGE] + 2)
        f.meds[Hava.PAIN] = min(Hava.medMax(Hava.PAIN, 3), f.meds[Hava.PAIN] + 1)
        f.grenades = max(2, f.grenades)
        wear(f, true, 3)
        wear(f, false, 3)
        if (f === player) {
            f.singleMode = false
            stabT = 0f
            aiming = false
            input.aim = false
            triggerHeld = true
            sounds.medal(2)
            buzz(80, 200)
            award = w.name.uppercase(java.util.Locale("tr")) + "!"
            awardSub = "3. seviye kask, yelek ve çanta, 8x dürbün, sağlık malzemesi"
            awardT = 2.4f
        } else showMsg("${f.name} yardım sandığını açtı: ${w.name}")
        val v = if (f === player) 1f else 0.8f * (1f - earDist(c.x, c.z) / 20f)
        if (v > 0.03f) { sounds.rackBack(0.8f, v); sounds.magIn(0.9f, v) }
    }

    // ---- Botlar ----

    private fun botAir(b: Fighter, dt: Float) {
        val s = b.ai ?: return
        if (b.air == Hava.IN_PLANE) {
            // Hedefine en yaklaştığı yerde atlar
            val d = (s.dropX - lift.x) * lift.dx + (s.dropZ - lift.z) * lift.dz
            if (d < 9f) leap(b)
            airMove(b, 0f, 0f, dt)
            return
        }
        val dx = s.dropX - b.x
        val dz = s.dropZ - b.z
        val l = sqrt(dx * dx + dz * dz)
        val k = if (l < 0.05f) 0f else min(1f, l / 6f) / l
        // Uçağın yolundan çok uzağa inecek olan, kimse görmezken daha hızlı süzülür: herkes tek hatta yığılmaz
        if (mode == SURVIVE && l > 25f && earDist(b.x, b.z) > 130f) { val q = min(34f * dt, l - 20f) / l; b.x += dx * q; b.z += dz * q }
        // Yerinin üstüne varınca düşüşte baş aşağı dalar, paraşütte ipleri çekip iner
        b.steer = if (l > 4f) (angDiff(atan2(dx, -dz), b.airYaw) * 0.8f).coerceIn(-1f, 1f) else 0f
        airMove(b, dx * k, dz * k, dt, (1f - l / 9f).coerceIn(0f, 1f))
        if (b.air > 0 && l > 1.5f) b.yaw = turn(b.yaw, atan2(dx, -dz), 2.5f * dt)
    }

    /** Botun kendine bakması: uzaklığa göre silah seçer, canı azsa ve kimse yokken sarar, sandığı açar. */
    private fun botCare(b: Fighter, s: Brain, dt: Float, sees: Boolean) {
        if (b.healT > 0f) { if (sees) stopHeal(b) else return }
        if (mode == SURVIVE) botGear(b, s, dt, sees)
        s.gunT -= dt
        val fight = s.state == B_FIGHT
        if (mode != SURVIVE && s.gunT <= 0f && b.reloadT <= 0f && !b.pumping) {
            s.gunT = 1.2f + Random.nextFloat()
            val d = if (fight) dist(b.x, b.z, s.lastX, s.lastZ) else 15f
            val gold = if (b.primary?.gold == true) 1 else if (b.side.gold) 0 else -1
            val far = b.primary?.scope == true && d > 28f
            val w = if (gold >= 0 && !(far && b.side.like == 3)) gold else if (far) 1 else if (b.primary?.scope == true) 0 else 1
            if (b.slot != w) select(b, w)
        }
        s.dangerT -= dt
        s.coverT -= dt
        if (sees) s.dangerT = max(s.dangerT, 6f)
        val low = if (s.dangerT > 0f) 62f else 78f
        if (b.hp < low && b.reloadT <= 0f && !sees) {
            val k = if (b.hp < 40f && b.meds[Hava.KIT] > 0) Hava.KIT else if (b.hp < 70f && b.meds[Hava.BANDAGE] > 0) Hava.BANDAGE else if (b.regen <= 0f && b.meds[Hava.PAIN] > 0) Hava.PAIN else -1
            if (k >= 0) {
                // Açıkta sarmaz: önce duvarın arkasına geçer. Yakında siper yoksa tehlike bitince çömelip sarar
                if (hidden(b.x, b.z, s) || s.dangerT < -5f && s.coverT > 0f) {
                    if (fight) { s.state = B_PATROL; s.target = null; botGoTo(b, b.x, b.z) }
                    s.fleeT = 0f
                    b.crouchWanted = true
                    startHeal(b, k); b.vx = 0f; b.vz = 0f; s.stuckT = 0f
                } else if (s.fleeT <= 0f && s.coverT <= 0f) seekCover(b, s)
            }
        }
        val c = crate
        if (c != null && c.landed && !c.opened && !sees && dist(b.x, b.z, c.x, c.z) < Hava.OPEN_R - 0.2f && Random.nextFloat() < dt * 1.5f) { openCrate(b); botPickPatrol(b) }
    }

    /** Bu nokta korunaklı mı? Tehlike varken tehdidin görmediği, yokken kapalı ya da duvar dibi yer. */
    private fun hidden(x: Float, z: Float, s: Brain): Boolean {
        val y = world.groundAt(x, z, 0.25f, 0.4f)
        if (s.dangerT > -4f && (s.lastX != 0f || s.lastZ != 0f)) {
            if (world.clear(s.lastX, 1.55f, s.lastZ, x, y + 1.15f, z) || world.clear(s.lastX, 1.55f, s.lastZ, x, y + 0.75f, z)) return false
        }
        if (!world.openSky(x, z, 0.3f)) return true
        var n = 0
        for (i in 0 until 8) {
            val a = i * 0.7854f
            if (!world.clear(x, y + 0.85f, z, x + sin(a) * 2.4f, y + 0.85f, z + cos(a) * 2.4f)) n++
        }
        return n >= (if (s.dangerT > -4f) 1 else 2)
    }

    /** En yakın siperi bulur ve oraya koşar; tehdide doğru gitmez. */
    private fun seekCover(b: Fighter, s: Brain): Boolean {
        s.coverT = 2.2f + Random.nextFloat()
        var best = -1
        var bs = 1e9f
        var tried = 0
        val was = dist(b.x, b.z, s.lastX, s.lastZ)
        world.nodesIn(b.x, b.z, 20f) { i ->
            val n = world.nodes[i]
            val d = dist(n[0], n[1], b.x, b.z)
            if (d > 22f) return@nodesIn
            val sc = d + max(0f, was - dist(n[0], n[1], s.lastX, s.lastZ)) * 1.3f + Random.nextFloat() * 3f
            if (sc >= bs || tried > 60) return@nodesIn
            tried++
            if (hidden(n[0], n[1], s)) { bs = sc; best = i }
        }
        if (best < 0) return false
        s.state = B_PATROL
        s.target = null
        s.seenY = -1f
        s.want = null
        s.holdT = 0f
        s.slideT = 0f
        b.crouchWanted = false
        botGoTo(b, world.nodes[best][0], world.nodes[best][1])
        s.fleeT = 2.5f + dist(b.x, b.z, world.nodes[best][0], world.nodes[best][1]) / 3f
        return true
    }

    /** Bir yerin çevresinde olan ya da oraya giden bot sayısı. */
    private fun crowd(x: Float, z: Float, r: Float, not: Fighter): Int = fighters.count { val q = it.ai; q != null && it !== not && it.alive && (dist(it.x, it.z, x, z) < r || dist(q.goalX, q.goalZ, x, z) < r) }

    /** Şu an bu kişiyle çatışan bot sayısı. */
    private fun onto(e: Fighter, not: Fighter): Int = fighters.count { val q = it.ai; q != null && it !== not && it.alive && q.target === e && q.state == B_FIGHT }

    /** Gidilecek özel yer varsa (yardım sandığı, sağlık malzemesi) oraya yollar. */
    private fun havaGoal(b: Fighter): Boolean {
        val s = b.ai ?: return false
        val c = crate
        if (c != null && !c.opened && dist(b.x, b.z, c.x, c.z) in 2f..75f && Random.nextFloat() < 0.75f) {
            s.state = B_PATROL
            val n = spotNear(b, c.x, c.z, 1.6f, 4.5f, false) ?: return false
            botGoTo(b, n[0], n[1])
            return true
        }
        if (b.hp < 60f && b.meds.sum() == 0) {
            val m = meds.filter { it.wait <= 0f }.minByOrNull { dist(b.x, b.z, it.x, it.z) } ?: return false
            if (dist(b.x, b.z, m.x, m.z) !in 1.2f..45f) return false
            s.state = B_PATROL
            botGoTo(b, m.x, m.z)
            return true
        }
        return false
    }

    // ================= Hayatta kalma türü =================

    val cars = ArrayList<Arac>()
    /** Oyuncunun binebileceği araç. */
    @Volatile var nearCar: Arac? = null
    /** Oyuncunun uzanabildiği yerdeki eşyalar, yakından uzağa. */
    @Volatile var around: List<Near> = emptyList()
    private var aroundT = 0f
    private var taking: Any? = null
    /** Botların birbirine verdiği hasarın çarpanı: elenme hızı alanın süresine uyar. */
    private var pace = 1f
    private var paceT = 0f
    private var hunt = false
    /** Çok hızlı elenirlerse oyuncudan uzaktaki botlar bir süre birbirine bulaşmaz. */
    private var peace = false
    private var byCar = false
    private var carStart = 0f
    private var camLook = 0f
    private var carYaw = 0f
    /** Aracı kendi gözünden sürüyor (1. şahıs). */
    val inCab get() = !thirdPerson && (player.car?.kind ?: 0) >= 4
    private var frameN = 0

    /** Hiçbir eşyası yok: yalnız kıyafet. */
    private fun bare(f: Fighter) {
        f.primary = null
        f.sidearm = null
        f.ammo.fill(0)
        f.mag[0] = 0
        f.mag[1] = 0
        f.sync()
        f.slot = 3
        f.held = Weapons.fist
        f.nades.fill(0)
        f.meds.fill(0)
        f.helmet = 0
        f.vest = 0
        f.bag = 0
        f.fit[0] = -1
        f.fit[1] = -1
        f.rank = 0
        f.owed = 0f
        f.ai?.want = null
    }

    /** Botun ineceği yer: eşya bulunan bir evin yakını. */
    private fun landSpot(): FloatArray {
        val l = world.loot[Random.nextInt(world.loot.size)]
        val k = nodeBy(l[0] + Random.nextFloat() * 24f - 12f, l[2] + Random.nextFloat() * 24f - 12f)
        return world.nodes[if (k >= 0) k else Random.nextInt(world.nodes.size)]
    }

    /** Bu noktaya en yakın yürüme noktası (8 metre içinde; yoksa -1). */
    private fun nodeBy(x: Float, z: Float): Int {
        var best = -1
        var bd = 64f
        world.nodesIn(x, z, 8f) { i ->
            val n = world.nodes[i]
            val d = (n[0] - x) * (n[0] - x) + (n[1] - z) * (n[1] - z)
            if (d < bd) { bd = d; best = i }
        }
        return best
    }

    private fun startSurvive() {
        // Eşyalar: her evde en az bir silah vardır, büyük yapılarda iki (yerler ev ev sıralıdır)
        val loot = world.loot
        val sure = BooleanArray(loot.size)
        var a = 0
        while (a < loot.size) {
            var b = a + 1
            while (b < loot.size && dist(loot[b][0], loot[b][2], loot[b - 1][0], loot[b - 1][2]) < 9f) b++
            val n = b - a
            if (n >= 3) { val i = a + Random.nextInt(n); sure[i] = true; if (n >= 10) sure[a + (i - a + n / 2) % n] = true }
            a = b
        }
        for ((i, p) in loot.withIndex()) {
            val k = if (sure[i]) 100 else Hayatta.pick(p[3].toInt())
            if (k < 0) continue
            if (k == 100) {
                val w = Hayatta.gun(p[3] > 1.5f)
                val d = Drop(w, p[0], p[1], p[2], Random.nextFloat() * 360f, max(1, (w.mag * (0.35f + Random.nextFloat() * 0.4f)).toInt()), 0)
                d.y = world.groundAt(p[0], p[2], 0.05f, p[1])
                d.side = if (Random.nextBoolean()) 88f else -88f
                d.roll = d.side
                d.rest = true
                d.optic = Weapons.stockOptic(w)
                drops.add(d)
                // Çoğu silahın yanında mermisi de vardır
                if (Random.nextFloat() < 0.72f) { val c = Hayatta.cal(w); lay(Hayatta.AMMO + c, Hayatta.PILE[c], p[0], p[1], p[2], 0.45f) }
            } else lay(k, if (Hayatta.isAmmo(k)) Hayatta.PILE[k - Hayatta.AMMO] else 1, p[0], p[1], p[2], 0f)
        }
        // Araçlar
        for (c in world.cars) cars.add(Arac(c[0].toInt(), c[1], c[2], PI.toFloat() - Math.toRadians(c[3].toDouble()).toFloat()).also { it.paint = if (c.size > 4) c[4].toInt() else 0; it.park(world, true) })
        // Alanın kapanacağı yer
        var end = world.nodes[0]
        for (i in 0 until 80) {
            end = world.nodes[Random.nextInt(world.nodes.size)]
            if (dist(end[0], end[1], world.cx, world.cz) < 470f && world.openSky(end[0], end[1], 1.2f)) break
        }
        zone.start(world.cx, world.cz, end[0], end[1])
        pace = 1f
        paceT = 0f
        hunt = false
        peace = false
    }

    private fun clearSurvive() {
        for (a in cars) { a.park(world, false); a.driver = null }
        cars.clear()
        shards.clear()
        shotCar = null
        shotCarT = 0f
        sounds.fire(0f)
        nearCar = null
        nearGap = null
        vaultT = 0f
        nearDoor = null
        wantOut = false
        around = emptyList()
        taking = null
        input.item = null
        for (f in fighters) f.car = null
        for (d in world.doors) { d.k = 0f; d.want = false; d.held = false; world.shut(d, true) }
        sounds.engine(false, false, 0f, 0f, 0f, 0f)
        zoneRest()
    }

    /** Yere bir eşya koyar; r: noktanın çevresinde boş bir yer. */
    private fun lay(k: Int, n: Int, x: Float, y: Float, z: Float, r: Float) {
        var px = x
        var pz = z
        if (r > 0f) for (i in 0 until 10) {
            val a = Random.nextFloat() * 6.2832f
            val q = r * (0.8f + Random.nextFloat() * 0.6f)
            val tx = x + sin(a) * q
            val tz = z + cos(a) * q
            if (world.blocked(tx, tz, 0.12f, y - 0.1f, y + 0.5f) || !world.clear(x, y + 0.3f, z, tx, y + 0.3f, tz)) continue
            px = tx
            pz = tz
            break
        }
        meds.add(Med(k, px, world.groundAt(px, pz, 0.05f, y), pz).also { it.n = n })
    }

    /** Ölenin üstündekilerin hepsi çevresine dökülür. */
    private fun spill(f: Fighter) {
        dropGun(f, 0f, 0f, 1)
        dropGun(f, 0f, 0f, 0)
        fun put(k: Int, n: Int = 1) = lay(k, n, f.x, f.y, f.z, 0.75f)
        for (c in 0..3) if (f.ammo[c] > 0) put(Hayatta.AMMO + c, f.ammo[c])
        for (k in 0..2) repeat(min(2, f.meds[k])) { put(k) }
        if (f.helmet >= 2) put(Hava.GEAR + f.helmet - 2)
        if (f.vest >= 2) put(Hava.GEAR + 2 + f.vest - 2)
        if (f.bag >= 2) put(Hava.GEAR + 4 + f.bag - 2)
        for (k in 0..2) if (f.nades[k] > 0) put(Hayatta.NADE + k)
        f.primary = null
        f.sidearm = null
        f.ammo.fill(0)
        f.sync()
        f.slot = 3
    }

    private fun surviveDeath(f: Fighter, from: Fighter) {
        val left = fighters.count { it.alive }
        f.rank = left + 1
        f.car?.let { it.driver = null; f.car = null; sounds.engine(false, false, 0f, 0f, 0f, 0f) }
        spill(f)
        if (phase != LIVE) return
        if (f === player) {
            killT = if (killer != null) KILLCAM else 0f
            champion = from
            lastWinner = 2
            for (q in fighters) { q.vx = 0f; q.vz = 0f }
            buyOpen = false
            matchOver = true
            phase = ROUND_END
            phaseT = max(4f, killT + 0.5f)
            return
        }
        if (left <= 1 && player.alive) endSolo(player)
        else if (left == 25 || left == 10 || left == 5 || left == 3 || left == 2) showMsg(if (left == 2) "Son rakip kaldı!" else "$left kişi kaldı")
    }

    private fun updateSurvive(dt: Float) {
        frameN++
        when (zone.update(dt)) {
            1 -> { showMsg("ALAN DARALIYOR!"); sounds.beep(0.7f, 0.8f) }
            2 -> showMsg("Yeni alan belli oldu: haritadaki beyaz daire")
        }
        for (f in fighters) if (f.bumpT > 0f) f.bumpT -= dt
        if (carHitT > 0f) carHitT -= dt
        paceT -= dt
        if (heardT > 0f) heardT -= dt
        if (paceT <= 0f) {
            paceT = 1f
            val k = (1f - (roundTime - phaseT) / (Zone.TOTAL * 0.92f)).coerceIn(0f, 1f)
            val want = 1f + (fighters.size - 1) * Math.pow(k.toDouble(), 1.2).toFloat()
            val now = fighters.count { it.alive }
            pace = if (now > want + 3f) 1.6f else if (now < want - 6f) 0.10f else if (now < want - 2f) 0.28f else 0.85f
            hunt = now > want + 2f
            peace = now < want - 0.5f && now > 2
        }
        updateDoors(dt)
        tickCars(dt)
        for (a in cars) if (a.driver == null && !a.parked) {
            a.coast(world, dt)
            if (a.parked) for (f in fighters) if (f.alive && f.air == 0 && f.car == null && dist(f.x, f.z, a.x, a.z) < 4f && world.blocked(f.x, f.z, R, f.y, f.y + f.height)) unstick(f)
        }
        // Yakındaki araç
        val p = player
        var near: Arac? = null
        if (p.alive && p.air == 0 && p.landT <= 0f && p.car == null && vaultT <= 0f) {
            var bd = 1.5f
            for (a in cars) {
                if (a.wreck || a.driver != null || abs(a.speed) > 1f || abs(a.y - p.y) > 1.3f) continue
                val g = a.gap(p.x, p.z)
                if (g < bd) { bd = g; near = a }
            }
        }
        nearCar = near
    }

    /** Yanındaki açık kapı: küçük düğmeyle kapatılır. */
    @Volatile var nearDoor: Door? = null

    /** Kapılar: biri yaklaşınca öbür yana doğru açılır ve öyle kalır; yalnız düğmeyle kapanır. */
    private fun updateDoors(dt: Float) {
        val me = player
        var mine: Door? = null
        var bd = 2.3f
        for (d in world.doors) {
            // Elle kapatılan kapı, kapatan uzaklaşana kadar yeniden açılmaz
            if (d.held && (!me.alive || me.car != null || dist(me.x, me.z, d.x, d.z) > 2.6f)) d.held = false
            if (!d.want) {
                var who: Fighter? = null
                for (f in fighters) {
                    if (abs(f.x - d.x) > 1.7f || abs(f.z - d.z) > 1.7f || !f.alive || f.air > 0 || f.y > 1.2f || f.car != null || d.held && f === me) continue
                    if (dist(f.x, f.z, d.x, d.z) < 1.6f) { who = f; break }
                }
                if (who != null) {
                    d.want = true
                    d.held = false
                    if (d.k <= 0.02f) {
                        d.side = if ((if (d.alongZ) who.x - d.x else who.z - d.z) > 0f) -1f else 1f
                        val v = (1f - earDist(d.x, d.z) / 18f).coerceAtLeast(0f)
                        if (v > 0.03f) sounds.door(true, v * v)
                        // Kanattaki mermi izleri havada kalmasın
                        impacts.removeAll { abs(it.x - d.x) < d.w && abs(it.z - d.z) < d.w && abs(if (d.alongZ) it.x - d.x else it.z - d.z) < 0.08f && it.y < d.h }
                    }
                }
            } else if (d.k > 0.9f && me.alive && me.car == null && me.y < 1.2f) {
                val g = dist(me.x, me.z, d.x, d.z)
                if (g < bd) { bd = g; mine = d }
            }
            val was = d.k
            d.k = if (d.want) min(1f, d.k + dt * 3.4f) else max(0f, d.k - dt * 2.4f)
            if (was > 0f && d.k == 0f) { val v = (1f - earDist(d.x, d.z) / 16f).coerceAtLeast(0f); if (v > 0.03f) sounds.door(false, v * v) }
            world.shut(d, d.k < 0.12f)
        }
        nearDoor = mine
    }

    private fun closeDoor() {
        val d = nearDoor ?: return
        // Kanadın kapanacağı yerde biri varsa kapanmaz
        if (fighters.any { it.alive && it.car == null && it.air == 0 && it.y < 1.2f && abs(if (d.alongZ) it.x - d.x else it.z - d.z) < R + 0.1f && abs(if (d.alongZ) it.z - d.z else it.x - d.x) < d.w / 2f + R }) { showMsg("Kapının önünden çekil"); return }
        d.want = false
        d.held = true
        nearDoor = null
        buzz(18, 80)
    }

    // ---- Yerden eşya alma ----

    /** Eşyaları kendiliğinden toplama açık mı ve her çeşitten en çok kaç tane (Hayatta.LIMIT_NAMES sırasıyla). */
    @Volatile var autoTake = true
    val limits = Hayatta.LIMIT_START.copyOf()

    /**
     * Yanından geçerken toplar: elindeki silahların mermisi, sağlık malzemesi, bomba, daha iyi kask, yelek ve çanta.
     * Hiç silahı yoksa ilk bulduğu silahı alır; kendi attığını geri almaz.
     */
    private fun autoPick(p: Fighter): Boolean {
        if (!autoTake || nadeOut || p.healT > 0f || p.takeT > 0f || phase != LIVE) return false
        val bare = p.primary == null && p.sidearm == null
        for (d in drops) {
            if (!d.rest || d.shed || abs(d.x - p.x) > AUTO_R || abs(d.z - p.z) > AUTO_R || abs(d.y - p.y) > 1.1f) continue
            val l = dist(d.x, d.z, p.x, p.z)
            if (l > AUTO_R || l > 0.7f && !world.clear(p.x, p.eyeY, p.z, d.x, d.y + 0.2f, d.z)) continue
            if (bare) { grab(d); return true }
            val c = Hayatta.cal(d.w)
            if (c >= 0 && d.mag > 0 && owns(p, c) && p.ammo[c] < min(limits[c], Hayatta.room(c, p.bag))) { emptyMag(p, d, limits[c]); return true }
        }
        for (m in meds) {
            if (m.wait > 0f || m.shed || abs(m.x - p.x) > AUTO_R || abs(m.z - p.z) > AUTO_R || abs(m.y - p.y) > 1.1f || !autoWants(p, m.kind)) continue
            val l = dist(m.x, m.z, p.x, p.z)
            if (l > AUTO_R || l > 0.7f && !world.clear(p.x, p.eyeY, p.z, m.x, m.y + 0.2f, m.z)) continue
            gather(p, m, if (Hayatta.isAmmo(m.kind)) limits[m.kind - Hayatta.AMMO] else 9999)
            buzz(12, 60)
            return true
        }
        return false
    }

    /** Bu mermiyi yakan bir silahı var mı? */
    fun owns(p: Fighter, cal: Int) = p.primary?.let { Hayatta.cal(it) } == cal || p.sidearm?.let { Hayatta.cal(it) } == cal

    private fun autoWants(p: Fighter, k: Int): Boolean {
        if (!wants(p, k)) return false
        if (Hayatta.isAmmo(k)) { val c = k - Hayatta.AMMO; return owns(p, c) && p.ammo[c] < limits[c] }
        if (Hayatta.isNade(k)) return p.nades[k - Hayatta.NADE] < limits[7 + k - Hayatta.NADE]
        if (k >= Hava.OPTIC) return optics[k - Hava.OPTIC] < 1 && p.fit[0] != k - Hava.OPTIC && p.fit[1] != k - Hava.OPTIC
        if (k < Hava.GEAR) return p.meds[k] < limits[4 + k]
        return true
    }

    /** Yerdeki silahın şarjöründeki mermiyi alır. */
    private fun emptyMag(p: Fighter, o: Drop, most: Int) {
        val c = Hayatta.cal(o.w)
        val n = min(o.mag, min(most, Hayatta.room(c, p.bag)) - p.ammo[c])
        if (n <= 0) { noteMed("Çantada yer yok"); return }
        p.ammo[c] += n
        o.mag -= n
        p.sync()
        sounds.pickup(0, 0.9f)
        noteMed("+$n  ${Hayatta.CAL_NAMES[c]} mermi")
    }

    /** Çantadan silah atma: mermisi çantada kalır. */
    private fun throwGun(s: Int) {
        val p = player
        if (mode != SURVIVE || phase != LIVE || !p.alive || p.air > 0 || p.car != null || p.takeT > 0f || (if (s == 1) p.primary else p.sidearm) == null) return
        cancelNade()
        stopHeal(p)
        dropGun(p, 0f, 0f, s)
        drops.lastOrNull()?.shed = true
        if (s == 1) p.primary = null else p.sidearm = null
        p.mag[s] = 0
        p.reloadT = 0f
        p.pumping = false
        p.shellPend = false
        aiming = false
        input.aim = false
        p.sync()
        if (p.slot == s) { p.slot = if (s == 1 && p.sidearm != null) 0 else if (s == 0 && p.primary != null) 1 else 3; tickDraw(p, 0f) }
        aroundT = 0f
        buzz(25, 100)
    }

    /** Çantadan yere bırakma: mermi, sağlık malzemesi ve bombanın o çeşidinin hepsi, dürbünün bir tanesi. Kendiliğinden geri toplanmaz. */
    private fun shedItem(k: Int) {
        val p = player
        if (mode != SURVIVE || phase != LIVE || !p.alive || p.air > 0) return
        if (p.car != null) { noteMed("Araçtayken eşya atılmaz"); return }
        val n0 = meds.size
        // Önüne, bir adım öteye düşer
        fun put(kind: Int, n: Int, i: Int = 0) {
            for (q in 0..6) {
                val a = p.yaw + (if (q % 2 == 0) 1f else -1f) * ((q + 1) / 2) * 0.5f + (if (i % 2 == 0) 1f else -1f) * ((i + 1) / 2) * 0.32f
                val x = p.x + sin(a) * 0.85f
                val z = p.z - cos(a) * 0.85f
                if (world.blocked(x, z, 0.12f, p.y + 0.05f, p.y + 0.6f) || !world.clear(p.x, p.y + 0.5f, p.z, x, p.y + 0.5f, z)) continue
                lay(kind, n, x, p.y, z, 0f)
                return
            }
            lay(kind, n, p.x, p.y, p.z, 0f)
        }
        val what: String
        if (Hayatta.isAmmo(k)) {
            val c = k - Hayatta.AMMO
            val n = p.ammo[c]
            if (n <= 0) return
            p.ammo[c] = 0
            p.sync()
            put(k, n)
            what = "$n  ${Hayatta.CAL_NAMES[c]} mermi"
        } else if (Hayatta.isNade(k)) {
            val c = k - Hayatta.NADE
            cancelNade()
            val n = p.nades[c]
            if (n <= 0) return
            p.nades[c] = 0
            for (i in 0 until n) put(k, 1, i)
            what = "$n ${Weapons.NADE_NAMES[c]}"
        } else if (k in Hava.OPTIC until Hayatta.AMMO) {
            if (optics[k - Hava.OPTIC] <= 0) return
            optics[k - Hava.OPTIC]--
            put(k, 1)
            what = Hayatta.label(k, 1)
        } else if (k in 0..2) {
            stopHeal(p)
            val n = p.meds[k]
            if (n <= 0) return
            p.meds[k] = 0
            for (i in 0 until n) put(k, 1, i)
            what = "$n ${Hava.MED_NAMES[k]}"
        } else return
        for (i in n0 until meds.size) meds[i].shed = true
        noteMed("$what yere atıldı")
        sounds.thud(0.25f)
        aroundT = 0f
        buzz(25, 100)
    }

    // ---- Hareketler (el sallama, alkış, takla...) ----

    private var emoteHp = 0f
    /** Şu anda hareket yapılabilir mi? Yalnız 3. şahıs görünümü olan türlerde. */
    val canMove get() = player.let { p -> hava && phase == LIVE && p.alive && p.air == 0 && p.landT <= 0f && p.car == null && p.onGround && vaultT <= 0f && p.prone < 0.05f && p.healT <= 0f && !nadeOut }

    private fun startMove(i: Int) {
        val p = player
        if (!canMove || career?.open(Career.MOVES[i]) == false) return
        input.crouch = false
        input.aim = false
        input.peek = 0
        aiming = false
        p.reloadT = 0f
        p.vx = 0f
        p.vz = 0f
        p.emote = i
        p.emoteT = 0f
        p.emoteYaw = p.yaw
        emoteHp = p.hp
    }

    /** Yürüyünce, ateş edince ya da vurulunca hareket yarıda kalır. */
    private fun moveTick(p: Fighter, dt: Float) {
        p.emoteT += dt
        if (p.emoteT >= MOVE_T[p.emote] || !canMove || p.hp < emoteHp || input.fire || input.aim || input.prone || input.crouch || p.reloadT > 0f ||
            input.moveX * input.moveX + input.moveY * input.moveY > 0.05f) p.emote = -1
        else emoteHp = p.hp
    }

    /** Ağdaki oyuncunun kıyafeti ve hareketi. */
    private fun netLook(f: Fighter, s: NetState) {
        f.look = s.look
        if (s.emote != f.emote) { f.emote = s.emote; f.emoteT = 0f; f.emoteYaw = s.v[3] }
    }

    // ---- Pencereden geçme ----

    /** Önünde zıplayınca geçilecek pencere (düğmenin üstünde yazar). */
    @Volatile var nearGap: Gap? = null
    var vaultT = 0f
    /** Geçişin neresinde (0..1) ve ellerin dayandığı pervaz noktası. */
    val vaultQ get() = 1f - vaultT / VAULT
    val vaultSill = FloatArray(3)
    private val va = FloatArray(3)
    private val vb = FloatArray(3)
    private var vaultTop = 0f
    private var vaultYaw = 0f

    /** Oyuncunun önündeki ve baktığı pencere. */
    private fun gapAhead(p: Fighter): Gap? {
        for (g in world.gaps) {
            if (abs(g.x - p.x) > 1.6f || abs(g.z - p.z) > 1.6f || g.y - p.y !in 0.3f..1.35f) continue
            val off = if (g.alongZ) p.x - g.x else p.z - g.z
            val side = if (g.alongZ) p.z - g.z else p.x - g.x
            if (abs(off) > 1.05f || abs(side) > g.w / 2f + 0.15f) continue
            val look = (if (g.alongZ) sin(p.yaw) else -cos(p.yaw)) * (if (off > 0f) -1f else 1f)
            if (look > 0.4f) return g
        }
        return null
    }

    /** Pencereye tırmanıp öbür yana atlar; öbür yan kapalıysa olmaz. */
    private fun vault(): Boolean {
        val p = player
        val g = gapAhead(p) ?: return false
        val off = if (g.alongZ) p.x - g.x else p.z - g.z
        val dir = if (off > 0f) -1f else 1f
        val lim = max(0f, g.w / 2f - R - 0.03f)
        val side = (if (g.alongZ) p.z - g.z else p.x - g.x).coerceIn(-lim, lim)
        for (d in floatArrayOf(0.62f, 0.8f, 1f, 1.25f, 1.5f)) {
            val x = if (g.alongZ) g.x + dir * d else g.x + side
            val z = if (g.alongZ) g.z + side else g.z + dir * d
            val floor = world.groundAt(x, z, R * 0.9f, g.y)
            val y = if (g.y - floor < 1.4f) floor else g.y - 0.15f
            if (world.blocked(x, z, R + 0.01f, y, y + 1.32f)) continue
            va[0] = p.x; va[1] = p.y; va[2] = p.z
            vb[0] = x; vb[1] = y; vb[2] = z
            vaultTop = g.y + 0.06f
            vaultSill[0] = if (g.alongZ) g.x else g.x + side
            vaultSill[1] = g.y + 0.03f
            vaultSill[2] = if (g.alongZ) g.z + side else g.z
            // Gövde pencereye döner
            vaultYaw = if (g.alongZ) (if (dir > 0f) 1.5708f else -1.5708f) else (if (dir > 0f) 3.1416f else 0f)
            vaultT = VAULT
            cancelNade()
            stopHeal(p)
            p.reloadT = 0f
            aiming = false
            input.aim = false
            sounds.step(0.35f)
            buzz(25, 90)
            return true
        }
        return false
    }

    private fun vaulting(p: Fighter, dt: Float) {
        val was = vaultQ
        vaultT = max(0f, vaultT - dt)
        val t = vaultQ
        fun ease(a: Float, b: Float): Float { val u = ((t - a) / (b - a)).coerceIn(0f, 1f); return u * u * (3f - 2f * u) }
        // Eller pervaza uzanır, sağ ayak pervaza basar, gövde eğilip aşar, sol bacak içeri çekilir (klip: "atla")
        val alongX = abs(sin(vaultYaw)) > 0.5f
        val from = if (alongX) abs(vaultSill[0] - va[0]) else abs(vaultSill[2] - va[2])
        val to = if (alongX) abs(vb[0] - vaultSill[0]) else abs(vb[2] - vaultSill[2])
        val s = along(VAULT_Z, t) + (from - VAULT_Z[0]) * (1f - ease(0f, 0.20f)) - (to + VAULT_Z[VAULT_Z.size - 1]) * ease(0.68f, 1f)
        val k = ease(0f, 0.22f)
        val x = if (alongX) vaultSill[0] - sin(vaultYaw) * s else va[0] + (vaultSill[0] - va[0]) * k
        val z = if (alongX) va[2] + (vaultSill[2] - va[2]) * k else vaultSill[2] + cos(vaultYaw) * s
        p.vx = (x - p.x) / max(dt, 0.004f)
        p.vz = (z - p.z) / max(dt, 0.004f)
        p.x = x
        p.z = z
        if (t < 0.7f) p.yaw += angDiff(vaultYaw, p.yaw) * min(1f, dt * 11f)
        // Klip pervazı hep aynı yükseklikte sayar; alçak ya da yüksek pervazda beden o kadar kayar
        val mid = vaultSill[1] - 0.03f - VAULT_S
        p.y = va[1] + (mid - va[1]) * ease(0.10f, 0.34f) + (vb[1] - mid) * ease(0.64f, 0.92f)
        // Ağırlık önce bir kola, sonra öbürüne biner
        viewRoll = 0.09f * sin(PI.toFloat() * ((t - 0.16f) / 0.40f).coerceIn(0f, 1f)) - 0.07f * sin(PI.toFloat() * ((t - 0.56f) / 0.34f).coerceIn(0f, 1f))
        if (was < 0.14f && t >= 0.14f) { sounds.thud(0.35f); buzz(18, 80) }
        if (was < 0.44f && t >= 0.44f) sounds.step(0.28f)
        if (was < 0.86f && t >= 0.86f) { sounds.step(0.4f); sounds.thud(0.3f); buzz(22, 90) }
        p.vy = 0f
        p.onGround = false
        p.crouch += (1f - p.crouch) * min(1f, dt * 16f)
        p.crouchWanted = true
        triggerHeld = true
        tpSwitch()
        tpSight()
        if (vaultT > 0f) return
        // Sırttaki silahını yeniden eline alır
        if (!p.melee) { p.held = Weapons.fist; tickDraw(p, 0f) }
        p.vx = p.vx.coerceIn(-2f, 2f)
        p.vz = p.vz.coerceIn(-2f, 2f)
    }

    private fun lookAround() {
        pick = null
        aroundT -= 0.016f
        if (aroundT > 0f) return
        aroundT = 0.12f
        val p = player
        if (!p.alive || p.air > 0 || p.landT > 0f || p.car != null) { if (around.isNotEmpty()) around = emptyList(); nearGap = null; return }
        nearGap = if (p.onGround && !input.prone && p.prone < 0.1f) gapAhead(p) else null
        if (autoPick(p)) aroundT = 0.09f
        val out = ArrayList<Near>()
        fun seen(x: Float, y: Float, z: Float, d: Float) = d < 0.7f || world.clear(p.x, p.eyeY, p.z, x, y + 0.2f, z)
        for (d in drops) {
            if (!d.rest || abs(d.x - p.x) > TAKE_R || abs(d.z - p.z) > TAKE_R || abs(d.y - p.y) > 1.1f) continue
            val l = dist(d.x, d.z, p.x, p.z)
            if (l > TAKE_R || !seen(d.x, d.y, d.z, l)) continue
            val same = has(d.w)
            if (same && d.mag <= 0) continue
            out.add(Near(d, d.w.name, if (same) "${d.mag} mermisini al" else Hayatta.CAL_NAMES[Hayatta.cal(d.w)] + "  •  ${d.mag} mermi", 100 + d.w.id, l, true))
        }
        for (m in meds) {
            if (abs(m.x - p.x) > TAKE_R || abs(m.z - p.z) > TAKE_R || abs(m.y - p.y) > 1.1f) continue
            val l = dist(m.x, m.z, p.x, p.z)
            if (l > TAKE_R || !seen(m.x, m.y, m.z, l)) continue
            out.add(Near(m, Hayatta.label(m.kind, m.n), "", m.kind, l, wants(p, m.kind)))
        }
        out.sortWith(compareBy<Near> { if (it.useful) 0 else 1 }.thenBy { it.dist })
        around = if (out.size > 6) out.subList(0, 6).toList() else out
    }

    /** Listeden dokunulan eşyaya eğilir; el yere değince alır. */
    private fun takeItem() {
        val o = input.item ?: around.firstOrNull()?.item ?: return
        input.item = null
        val p = player
        if (mode != SURVIVE || phase != LIVE || !p.alive || p.air > 0 || p.landT > 0f || p.car != null || windT >= 0f) return
        cancelNade()
        stopHeal(p)
        // Önceki eşya hâlâ alınmadıysa beklemeden alınır
        taking?.let { grab(it) }
        taking = o
        p.takeT = TAKE_LEN
        aiming = false
        input.aim = false
        p.reloadT = 0f
    }

    private fun taking(p: Fighter, dt: Float) {
        p.takeT -= dt
        if (p.takeT < TAKE_LEN - TAKE_AT) taking?.let { taking = null; grab(it) }
    }

    private fun grab(o: Any) {
        val p = player
        aroundT = 0f
        if (o is Drop) {
            if (o !in drops || dist(o.x, o.z, p.x, p.z) > 2.6f) return
            if (has(o.w)) {
                // Aynı silah: yalnız şarjöründeki mermi alınır
                emptyMag(p, o, 9999)
            } else {
                drops.remove(o)
                takeGun(o.w, o.mag, 0, o.optic)
                p.sync()
                sounds.pickup(4, 1f)
                noteMed(o.w.name + " alındı")
            }
            buzz(22, 100)
            return
        }
        val m = o as? Med ?: return
        if (m !in meds || dist(m.x, m.z, p.x, p.z) > 2.6f) return
        if (!wants(p, m.kind)) { noteMed(if (m.kind in Hava.GEAR until Hava.OPTIC) "Sendeki daha iyi" else "Çantada yer yok"); return }
        gather(p, m)
        buzz(18, 80)
    }

    /** Malzemeyi üstüne alır; değiştirdiği kask, yelek ya da çanta yerde kalır. */
    private fun gather(f: Fighter, m: Med, most: Int = 9999) {
        val k = m.kind
        val me = f === player
        var note = "+1 " + Hayatta.label(k, 1)
        var snd = 1
        if (Hayatta.isAmmo(k)) {
            val c = k - Hayatta.AMMO
            val n = min(m.n, min(most, Hayatta.room(c, f.bag)) - f.ammo[c])
            f.ammo[c] += n
            m.n -= n
            if (m.n <= 0) meds.remove(m)
            f.sync()
            note = "+$n  ${Hayatta.CAL_NAMES[c]} mermi"
            snd = 0
        } else {
            meds.remove(m)
            if (Hayatta.isNade(k)) { f.nades[k - Hayatta.NADE]++; snd = 3 }
            else if (k >= Hava.OPTIC) { if (me) optics[k - Hava.OPTIC]++; note = Hayatta.label(k, 1) + "  •  çantadan tak"; snd = 3 }
            else if (Hava.bagKind(k)) { if (f.bag >= 2) lay(Hava.GEAR + 4 + f.bag - 2, 1, m.x, m.y, m.z, 0f); f.bag = Hava.gearLevel(k); note = "${f.bag}. seviye çanta: daha çok eşya taşırsın" }
            else if (k >= Hava.GEAR) {
                val hat = Hava.helmetKind(k)
                val old = if (hat) f.helmet else f.vest
                if (old >= 2) lay(Hava.GEAR + (if (hat) 0 else 2) + old - 2, 1, m.x, m.y, m.z, 0f)
                wear(f, hat, Hava.gearLevel(k))
                note = "${Hava.gearLevel(k)}. seviye ${if (hat) "kask" else "yelek"} takıldı"
                snd = if (hat) 2 else 1
            } else f.meds[k]++
        }
        if (me) { sounds.pickup(snd, 1f); noteMed(note) }
        else { val v = 0.6f * (1f - earDist(f.x, f.z) / 9f); if (v > 0.03f) sounds.pickup(snd, v) }
    }

    // ---- Araç ----

    /** İnme isteği: araç kendiliğinden durur, sonra iner. */
    private var wantOut = false

    /** Düğmeye basılınca doğrudan direksiyonun başındadır: kapı ve oturma beklemesi yok. */
    private fun enterCar(a: Arac) {
        val p = player
        if (a.wreck || a.driver != null || p.air > 0 || p.landT > 0f) return
        cancelNade()
        stopHeal(p)
        taking = null
        p.takeT = 0f
        a.park(world, false)
        a.driver = p
        p.car = a
        wantOut = false
        nearGap = null
        input.prone = false
        input.crouch = false
        input.aim = false
        aiming = false
        p.prone = 0f
        p.proneWanted = false
        p.reloadT = 0f
        p.pumping = false
        p.shellPend = false
        p.drawT = -1f
        p.clip = ""
        carStart = if (a.moto) 0.75f else 1.05f
        camLook = 0f
        carYaw = a.yaw
        a.dial = 0f
        a.dialR = 0f
        p.yaw = if (thirdPerson) a.yaw + angDiff(p.yaw, a.yaw) else a.yaw
        if (!thirdPerson && a.kind >= 4) p.pitch = Arac.EYE[a.kind - 4][3]
        if (!a.moto) sounds.carDoor(0.8f)
        sounds.starter(a.moto)
        nearCar = null
        buzz(40, 120)
    }

    private fun leaveCar() {
        val p = player
        val a = p.car ?: return
        wantOut = false
        // Önce sürücü tarafı (sol), olmazsa sağ, arka, ön
        val rx = -a.fz
        val rz = a.fx
        val s = a.half + 0.5f
        val e = a.len / 2 + 0.5f
        val at = arrayOf(floatArrayOf(-s, 0.2f), floatArrayOf(-s, -0.9f), floatArrayOf(-s, 1.1f), floatArrayOf(s, 0.2f), floatArrayOf(s, -0.9f), floatArrayOf(s, 1.1f), floatArrayOf(0f, -e), floatArrayOf(0f, e))
        var ok = false
        for (o in at) {
            val x = a.x + rx * o[0] + a.fx * o[1]
            val z = a.z + rz * o[0] + a.fz * o[1]
            if (world.isle && dist(x, z, world.cx, world.cz) > world.shoreR(x - world.cx, z - world.cz) - 0.1f || world.blocked(x, z, R + 0.02f, a.y, a.y + 1.76f) || !world.clear(a.x, a.y + 0.9f, a.z, x, a.y + 0.9f, z)) continue
            p.x = x
            p.z = z
            ok = true
            break
        }
        if (!ok) { p.x = a.x; p.z = a.z }
        p.y = if (ok) a.y else a.y + Arac.ROOF[a.kind]
        p.car = null
        a.driver = null
        p.vx = a.vx * 0.3f
        p.vz = a.vz * 0.3f
        p.vy = 0f
        p.crouch = 0.6f
        p.clip = ""
        // Silahını sırtından yeniden alır
        if (!p.melee) { p.held = Weapons.fist; tickDraw(p, 0f) }
        triggerHeld = true
        sounds.engine(false, false, 0f, 0f, 0f, 0f)
        if (!a.moto) sounds.carDoor(1f)
        tpReset()
    }

    /** Sürüş: çubuk ileri gaz, geri fren ve geri vites, yana direksiyon. */
    private fun drive(p: Fighter, a: Arac, dt: Float) {
        fun cut(v: Float) = if (abs(v) < 0.12f) 0f else ((abs(v) - 0.12f) / 0.62f).coerceAtMost(1f) * (if (v < 0f) -1f else 1f)
        if (carStart > 0f) carStart -= dt
        val on = carStart <= 0.15f
        val side = cut(input.moveX)
        var push = cut(-input.moveY)
        // Çubuk yana itilince de araç yavaşça ilerler: dönmek için ayrıca gaz aramak gerekmez
        if (input.moveY < 0.25f) push = max(push, 0.45f * abs(side))
        a.update(world, dt, if (on && !wantOut) push else 0f, side, input.use || wantOut)
        if (wantOut && abs(a.speed) < 2.5f) { leaveCar(); return }
        val seat = if (a.moto) 0f else if (a.kind == 5) -0.27f else -0.36f
        p.x = a.x - a.fz * seat
        p.z = a.z + a.fx * seat
        p.y = a.y
        p.vx = a.vx
        p.vz = a.vz
        p.vy = 0f
        p.onGround = true
        p.crouch = if (a.moto) 0.45f else 0.9f
        p.prone = 0f
        input.fire = false
        input.aim = false
        aiming = false
        triggerHeld = true
        val v = sqrt(a.vx * a.vx + a.vz * a.vz)
        if (a.hit > 2.2f && p.bumpT <= 0f) {
            p.bumpT = 0.35f
            sounds.crash(min(1f, 0.25f + a.hit / 16f), a.hit > 8f)
            shake = max(shake, min(1f, a.hit / 14f))
            buzz(90, min(255, 90 + (a.hit * 10f).toInt()))
            for (i in 0..5) { val q = i * 1.047f; fx.chip(a.x + a.fx * a.len / 2, a.y + 0.6f, a.z + a.fz * a.len / 2, sin(q), 0.8f, cos(q), 0) }
            if (a.hit > 5f) harm(a, (a.hit - 4f) * a.tough * 0.011f, null)
            if (a.wreck || p.car == null) return
            if (a.hit > 9f) hitByCar(p, (a.hit - 8f) * 3.2f, p, a)
            if (!p.alive) return
        }
        // Çarptığı kişi
        if (v > 3.2f) for (f in fighters) {
            if (f === p || !f.alive || f.air > 0 || f.bumpT > 0f || abs(f.x - a.x) > 4f || abs(f.z - a.z) > 4f || abs(f.y - a.y) > 1.3f || a.gap(f.x, f.z) > 0.38f) continue
            f.bumpT = 0.7f
            sounds.crash(min(1f, 0.35f + v / 22f), false)
            shake = max(shake, 0.35f)
            hitByCar(f, (v - 2f) * (if (a.moto) 7.5f else 10.5f), p, a)
            if (f.alive) { f.vx += a.vx * 0.8f; f.vz += a.vz * 0.8f; f.vy = 2f; f.onGround = false }
            a.vx *= 0.93f
            a.vz *= 0.93f
        }
        // Lastikten çıkan duman ve toz
        if (a.skid > 0.35f && frameN % 3 == 0) {
            val b = -a.len * 0.32f
            val q = if (frameN % 2 == 0) a.half * 0.8f else -a.half * 0.8f
            fx.gunSmoke(a.x + a.fx * b - a.fz * q, a.y + 0.12f, a.z + a.fz * b + a.fx * q, 0f, 0.4f, 0f, 1.5f * a.skid)
        }
        // İnik lastikle gitmek: jant yeri döver, sert yerde kıvılcım, toprakta toz çıkar
        val bad = a.limp
        if (bad > 0.5f && v > 1.5f) {
            shake = max(shake, min(0.2f, 0.05f * bad * (v / 10f)))
            if (v > 4f && frameN % 3 == 0) {
                val i = Random.nextInt(4)
                if (a.flat[i] > 0.6f && !(a.moto && i % 2 == 1)) {
                    val wx = a.x + a.fx * a.ahead(i) - a.fz * a.aside(i)
                    val wz = a.z + a.fz * a.ahead(i) + a.fx * a.aside(i)
                    val soil = world.under(wx, wz, a.y)
                    if (soil == 0) { if (v > 7f) fx.chip(wx, a.y + 0.03f, wz, -a.fx, 0.5f, -a.fz, 1) } else fx.kick(wx, a.y, wz, a.fx * 2f, a.fz * 2f, if (soil == 1) 1 else 2)
                }
            }
        }
        if (on) sounds.engine(true, a.moto, a.rpm, a.gas, v / 24f, a.skid, if (v > 1f) min(1f, bad) else 0f)
    }

    private fun hitByCar(f: Fighter, dmg: Float, from: Fighter, a: Arac) {
        byCar = true
        damage(f, dmg, from, false, false, a.vx, a.vz)
        byCar = false
    }

    /** 1. şahısta sürücünün gözü, 3. şahısta aracı arkadan izleyen kamera; parmakla çevrilir, bırakınca yavaşça aracın arkasına döner. */
    private fun driveCam(dt: Float) {
        val p = player
        val a = p.car ?: return
        spec = p
        specInside = inCab
        camR = 0f
        camUp = 0f
        val spun = angDiff(a.yaw, carYaw)
        carYaw = a.yaw
        if (abs(look[0]) + abs(look[1]) > 0.6f) camLook = 1.4f else camLook -= dt
        if (inCab) {
            // Baş araçla birlikte döner, viraja biraz önden bakar; göz yeri Renderer'da koltuğa bağlanır
            val e = Arac.EYE[a.kind - 4]
            p.yaw += spun
            if (camLook <= 0f) {
                p.yaw += angDiff(a.yaw + a.steer * 0.30f, p.yaw) * min(1f, dt * 4f)
                p.pitch += (e[3] - p.pitch) * min(1f, dt * 4f)
            }
            p.yaw = a.yaw + angDiff(p.yaw, a.yaw).coerceIn(-2.2f, 2.2f)
            p.pitch = p.pitch.coerceIn(-1.0f, 0.6f)
            camX = p.x + a.fx * e[2]
            camY = a.y + e[1]
            camZ = p.z + a.fz * e[2]
            camDX = sin(p.yaw) * cos(p.pitch)
            camDY = sin(p.pitch)
            camDZ = -cos(p.yaw) * cos(p.pitch)
            return
        }
        if (camLook <= 0f && abs(a.speed) > 1f) {
            p.yaw += angDiff(a.yaw, p.yaw) * min(1f, dt * 2.6f)
            p.pitch += (-0.17f - p.pitch) * min(1f, dt * 2f)
        }
        p.pitch = p.pitch.coerceIn(-1.1f, 0.35f)
        val far = (if (a.moto) 4.4f else if (a.kind == 3) 8f else 6.6f) + min(1.6f, abs(a.speed) * 0.06f)
        val cp = cos(p.pitch)
        val dx = sin(p.yaw) * cp
        val dy = sin(p.pitch)
        val dz = -cos(p.yaw) * cp
        val ty = a.y + (if (a.moto) 1.45f else if (a.kind == 3) 2.4f else 1.75f)
        world.raycast(a.x, ty, a.z, -dx, -dy, -dz, far + 0.3f, camHit)
        val d = max(0.8f, (if (camHit.hit) camHit.t else far + 0.3f) - 0.3f)
        camX = a.x - dx * d
        camY = max(a.y + 0.4f, ty - dy * d)
        camZ = a.z - dz * d
        camDX = dx
        camDY = dy
        camDZ = dz
    }

    // ---- Hayatta kalma botları ----

    /** Uzaktaki botlar üç karede bir güncellenir. */
    private fun botTick(f: Fighter, dt: Float) {
        if (mode != SURVIVE || !f.alive || f.air > 0) { updateBot(f, dt); return }
        f.owed += dt
        if ((frameN + f.team) % 3 != 0 && earDist(f.x, f.z) > 85f) return
        val d = min(f.owed, 0.12f)
        f.owed = 0f
        updateBot(f, d)
    }

    /** Silahın bot için değeri. */
    private fun worth(w: Weapon?) = when (w?.id) { null, 17 -> 0; 0 -> 1; 6, 20 -> 2; 7 -> 3; 3 -> 4; 1, 23 -> 5; 21 -> 6; 8 -> 7; 9 -> 7; 4 -> 7; 2, 24 -> 8; 22 -> 9; else -> 0 } + (if (w?.gold == true) 4 else 0)

    private fun loaded(b: Fighter, s: Int): Boolean = (if (s == 1) b.primary else b.sidearm) != null && b.mag[s] + b.reserve[s] > 0

    /** Yakındaki eşyayı alır, elindekiler arasında uygun silahı seçer, alanı düşünür. */
    private fun botGear(b: Fighter, s: Brain, dt: Float, sees: Boolean) {
        s.lootT -= dt
        if (s.lootT <= 0f && b.reloadT <= 0f) {
            s.lootT = 0.35f + Random.nextFloat() * 0.2f
            var g: Drop? = null
            for (d in drops) {
                if (!d.rest || d.mag <= 0 || abs(d.x - b.x) > 1.6f || abs(d.z - b.z) > 1.6f || abs(d.y - b.y) > 1.1f) continue
                if (b.primary == null || b.sidearm == null || worth(d.w) > min(worth(b.primary), worth(b.sidearm)) + 1) { g = d; break }
            }
            if (g != null && g.w !== b.primary && g.w !== b.sidearm) {
                val w = g.w
                val q = if (b.primary == null) 1 else if (b.sidearm == null) 0 else if (worth(b.primary) < worth(b.sidearm)) 1 else 0
                drops.remove(g)
                dropGun(b, 0f, 0f, q)
                b.give(w, q)
                b.mag[q] = g.mag
                b.fit[q] = g.optic
                // Botun eli boş kalmasın: silahla birlikte biraz mermi bulmuş sayılır
                val c = Hayatta.cal(w)
                b.ammo[c] = min(Hayatta.room(c, b.bag), b.ammo[c] + w.mag * 2)
                b.sync()
                s.gunT = 0.6f
                s.want = null
                val v = 0.6f * (1f - earDist(b.x, b.z) / 9f)
                if (v > 0.03f) sounds.pickup(4, v)
            } else for (m in meds) {
                if (abs(m.x - b.x) > 1.5f || abs(m.z - b.z) > 1.5f || abs(m.y - b.y) > 1.1f || !wants(b, m.kind)) continue
                gather(b, m)
                s.want = null
                break
            }
        }
        if (s.gunT <= 0f && b.reloadT <= 0f && !b.pumping) {
            s.gunT = 0.9f + Random.nextFloat()
            val far = if (s.state == B_FIGHT) dist(b.x, b.z, s.lastX, s.lastZ) else 15f
            var best = 3
            var bs = 0f
            for (q in 0..1) {
                if (!loaded(b, q)) continue
                val w = if (q == 1) b.primary!! else b.sidearm!!
                var sc = 1f + worth(w)
                if (far > w.range) sc *= 0.4f
                if (w.scope && far < 22f) sc *= 0.35f
                if (sc > bs) { bs = sc; best = q }
            }
            if (b.slot != best) select(b, best)
        }
        // Alan yaklaşıyorsa işini bırakıp yola çıkar
        s.zoneT -= dt
        if (s.zoneT <= 0f) {
            s.zoneT = 1.5f + Random.nextFloat() * 1.5f
            if (!sees && s.state != B_FIGHT && mustRun(b) && dist(s.goalX, s.goalZ, zone.nx, zone.nz) > zone.nr) { s.holdT = 0f; surviveGoal(b) }
        }
    }

    /** Yeni alana yetişmek için yola çıkma zamanı geldi mi? */
    private fun mustRun(b: Fighter): Boolean {
        val q = zone
        val go = dist(b.x, b.z, q.nx, q.nz) - q.nr * 0.85f
        if (go <= 0f) return false
        if (dist(b.x, b.z, q.x, q.z) > q.r - 5f) return true
        return go / 4f * 1.4f + 6f > (if (q.closing) q.t * 0.4f else q.t + 12f)
    }

    private fun surviveGoal(b: Fighter) {
        val s = b.ai ?: return
        s.state = B_PATROL
        val q = zone
        if (mustRun(b)) {
            for (i in 0 until 40) {
                val a = Random.nextFloat() * 6.2832f
                val r = q.nr * 0.75f * sqrt(Random.nextFloat())
                val k = nodeBy(q.nx + sin(a) * r, q.nz + cos(a) * r)
                if (k < 0) continue
                botGoTo(b, world.nodes[k][0], world.nodes[k][1])
                return
            }
        }
        fun taken(x: Float, z: Float) = fighters.any { it !== b && it.alive && it.ai != null && abs(it.ai!!.goalX - x) < 0.9f && abs(it.ai!!.goalZ - z) < 0.9f }
        fun inside(x: Float, z: Float) = dist(x, z, q.x, q.z) < q.r - 6f
        val armed = loaded(b, 0) || loaded(b, 1)
        val prev = s.want
        s.want = null
        var best: Any? = null
        var gx = 0f
        var gz = 0f
        var bd = if (armed) 26f else 95f
        if (!armed || b.primary == null || b.sidearm == null && Random.nextFloat() < 0.5f) for (d in drops) {
            if (!d.rest || d.mag <= 0 || d.y > 0.6f || d === prev || abs(d.x - b.x) > bd || abs(d.z - b.z) > bd) continue
            val l = dist(d.x, d.z, b.x, b.z)
            if (l < bd && inside(d.x, d.z) && !taken(d.x, d.z)) { bd = l; best = d; gx = d.x; gz = d.z }
        }
        if (armed && best == null && !hunt && Random.nextFloat() < 0.75f) {
            bd = 32f
            for (m in meds) {
                if (m.y > 0.6f || m === prev || abs(m.x - b.x) > bd || abs(m.z - b.z) > bd || !wants(b, m.kind)) continue
                if (Hayatta.isAmmo(m.kind) && Hayatta.cal(b.primary ?: b.side) != m.kind - Hayatta.AMMO) continue
                val l = dist(m.x, m.z, b.x, b.z)
                if (l < bd && inside(m.x, m.z) && !taken(m.x, m.z)) { bd = l; best = m; gx = m.x; gz = m.z }
            }
        }
        if (best != null) { s.want = best; botGoTo(b, gx, gz); return }
        val c = crate
        if (armed && c != null && !c.opened && dist(b.x, b.z, c.x, c.z) in 2f..90f && inside(c.x, c.z) && Random.nextFloat() < 0.5f) {
            spotNear(b, c.x, c.z, 1.6f, 4.5f, false)?.let { botGoTo(b, it[0], it[1]); return }
        }
        if (armed && Random.nextFloat() < (if (hunt) 0.7f else 0.12f)) {
            // Oyuncunun üstüne en çok iki kişi gider; çoğu av başka botlardır
            val e = fighters.filter { it !== b && it.alive && it.air == 0 && inside(it.x, it.z) && crowd(it.x, it.z, 30f, b) < 3 }.minByOrNull { dist(it.x, it.z, b.x, b.z) }
            if (e != null) {
                val k = nodeBy(e.x + Random.nextFloat() * 14f - 7f, e.z + Random.nextFloat() * 14f - 7f)
                if (k >= 0) { botGoTo(b, world.nodes[k][0], world.nodes[k][1]); return }
            }
        }
        // Dolaşır: bulunduğu yerin çevresinde, alanın içinde
        for (i in 0 until 24) {
            val a = Random.nextFloat() * 6.2832f
            val r = 10f + Random.nextFloat() * (if (armed) 34f else 60f)
            val x = b.x + sin(a) * r
            val z = b.z + cos(a) * r
            if (i < 18 && dist(x, z, q.nx, q.nz) > q.nr * 0.95f && dist(b.x, b.z, q.nx, q.nz) < q.nr || !inside(x, z) && i < 20) continue
            if (i < 14 && q.r > 70f && crowd(x, z, 24f, b) >= 2) continue
            val k = nodeBy(x, z)
            if (k < 0) continue
            botGoTo(b, world.nodes[k][0], world.nodes[k][1])
            return
        }
        val k = world.nearestNode(q.nx, q.nz, false)
        botGoTo(b, world.nodes[k][0], world.nodes[k][1])
    }

    // ================= Botlar (takım arkadaşları ve rakipler) =================

    private fun enemiesOf(b: Fighter) = fighters.filter { it.team != b.team && it.alive && it.air == 0 }

    /**
     * Devriye hedefi: takım arkadaşlarının gittiği yerlerden ve kendi bulunduğu yerden uzak,
     * karşı tarafa doğru bir nokta. Round uzarsa rakibin gerçek yerine yaklaşır.
     */
    private fun botPickPatrol(b: Fighter) {
        val s = b.ai ?: return
        if (mode == BOMB) { botTask(b); return }
        if (mode == SURVIVE) { surviveGoal(b); return }
        if (mode == DROP && havaGoal(b)) return
        val t = roundTime - phaseT
        val foes = enemiesOf(b)
        val chase = foes.isNotEmpty() && phase == LIVE && t > (if (world.big) 28f else 45f) && Random.nextFloat() < 0.6f || ffa && foes.isNotEmpty() && Random.nextFloat() < 0.75f
        val e = if (!chase) null else if (ffa) foes.sortedBy { dist(it.x, it.z, b.x, b.z) }.take(2).random() else foes[Random.nextInt(foes.size)]
        // Karşı takımın başladığı kenar (rakip için batı, bizim takım için doğu)
        val edge = if (ffa) 0f else if (b.team == 0) world.nodes.maxOf { it[0] } else world.nodes.minOf { it[0] }
        var best: FloatArray? = null
        var bestS = -1e9f
        repeat(14) {
            val n = world.nodes[Random.nextInt(world.nodes.size)]
            val d = dist(n[0], n[1], b.x, b.z)
            var sc = Random.nextFloat() * 9f
            if (d < 7f) sc -= 14f
            if (d > 28f) sc -= (d - 28f) * 0.6f
            sc -= if (e != null) dist(n[0], n[1], e.x, e.z) * 0.7f else if (ffa) 0f else abs(n[0] - edge) * (if (world.big) 0.3f else 0.12f)
            for (o in fighters) {
                val q = o.ai ?: continue
                if (o === b || o.team != b.team || !o.alive) continue
                if (dist(n[0], n[1], q.goalX, q.goalZ) < 9f) sc -= 9f
                if (dist(n[0], n[1], o.x, o.z) < 7f) sc -= 5f
            }
            if (sc > bestS) { bestS = sc; best = n }
        }
        val g = best ?: return
        s.state = B_PATROL
        botGoTo(b, g[0], g[1])
    }

    /** Beklerken bakılacak yön: en uzağı gören, tercihen karşı tarafa dönük açı (duvara ya da sırtı dönük durmaz). */
    private fun openYaw(b: Fighter): Float {
        val toFoe = if (ffa) 0f else if (b.team == (if (mode == BOMB) atkTeam else 0)) 1f else -1f
        var best = b.yaw
        var bestS = -1f
        val off = Random.nextFloat() * 0.5f
        for (i in 0 until 12) {
            val a = off + i * (2 * PI / 12).toFloat()
            val dx = sin(a)
            val dz = -cos(a)
            world.raycast(b.x, b.eyeY, b.z, dx, 0f, dz, 24f, rh)
            val sc = (if (rh.hit) rh.t else 24f) + dx * toFoe * 7f + Random.nextFloat() * 4f
            if (sc > bestS) { bestS = sc; best = a }
        }
        return best
    }

    private fun botGoTo(b: Fighter, x: Float, z: Float) {
        val s = b.ai ?: return
        s.goalX = x
        s.goalZ = z
        if (world.walkable(b.x, b.z, x, z)) {
            s.path = IntArray(0)
            s.pathI = 0
            return
        }
        val a = world.nearestNode(b.x, b.z, true)
        val c = world.nearestNode(x, z, true)
        s.path = if (world.big && dist(b.x, b.z, x, z) > 30f) world.path(a, c, 1.1f, s.route) else world.path(a, c)
        s.pathI = 0
        // Yol yeniden çizilince arkadaki noktaya geri dönmez: doğrudan gidebildiği ilk noktadan başlar
        while (s.pathI < 3 && s.pathI + 1 < s.path.size) { val m = world.nodes[s.path[s.pathI + 1]]; if (world.straight(b.x, b.z, m[0], m[1])) s.pathI++ else break }
        s.stuckT = 0f
    }

    /**
     * Silah/patlama sesi: karşı takımdan en yakın iki bot bakmaya gider, her biri sesin başka bir yanına.
     * Diğerleri kendi yoluna devam eder; böylece herkes aynı noktaya yığılmaz. team: sesi çıkaran (-1 herkes).
     */
    private fun botHear(x: Float, z: Float, team: Int) {
        if (mode == SURVIVE) { surviveHear(x, z, team); return }
        val near = fighters.filter { b ->
            val s = b.ai
            s != null && b.alive && b.team != team && !busy(b) && !(b.strict && b.melee) && s.state != B_FIGHT && s.hearT <= 0f && dist(x, z, b.x, b.z) < 26f
        }.sortedBy { dist(x, z, it.x, it.z) }.take(2)
        for (b in near) {
            val s = b.ai!!
            s.hearT = 3f + Random.nextFloat() * 2f
            s.lastX = x
            s.lastZ = z
            botApproach(b, x, z)
        }
    }

    private var heardT = 0f
    /**
     * Hayatta kalma: silah sesine herkes koşmaz. Duyan çoğu bot durup o yana bakar ya da siperine çekilir;
     * çevrede başka avcı yoksa yalnız biri, o da arada bir, bakmaya gelir.
     */
    private fun surviveHear(x: Float, z: Float, team: Int) {
        for (b in fighters) {
            val s = b.ai ?: continue
            if (!b.alive || b.air > 0 || b.team == team || s.state == B_FIGHT || s.hearT > 0f || s.fleeT > 0f || b.healT > 0f) continue
            if (abs(b.x - x) > 60f || abs(b.z - z) > 60f) continue
            val d = dist(x, z, b.x, b.z)
            if (d > 60f) continue
            s.hearT = 7f + Random.nextFloat() * 8f
            if (b.melee || mustRun(b)) continue
            if (heardT <= 0f && d < 45f && b.hp > 60f && Random.nextFloat() < 0.35f && fighters.count { val q = it.ai; q != null && it !== b && it.alive && q.state != B_PATROL && dist(it.x, it.z, x, z) < 50f } < 2) {
                heardT = 14f + Random.nextFloat() * 8f
                s.lastX = x
                s.lastZ = z
                botApproach(b, x, z)
            } else if (d < 38f) {
                s.lastX = x
                s.lastZ = z
                if (Random.nextFloat() < 0.4f) { s.dangerT = max(s.dangerT, 2f); if (seekCover(b, s)) continue }
                s.holdT = 1.5f + Random.nextFloat() * 2.5f
                s.holdYaw = atan2(x - b.x, -(z - b.z))
                s.lookT = 0f
            }
        }
    }

    /** Sıkışan bota en açık yönü bulur. */
    private fun botSlide(b: Fighter) {
        val s = b.ai ?: return
        var bestS = -1f
        for (i in 0 until 16) {
            val a = i * (PI / 8).toFloat() + Random.nextFloat() * 0.2f
            val dx = sin(a)
            val dz = -cos(a)
            var free = 0
            while (free < 8 && !world.blocked(b.x + dx * 0.15f * (free + 1), b.z + dz * 0.15f * (free + 1), R, b.y, b.y + b.height)) free++
            val sc = free + Random.nextFloat() * 2f
            if (sc > bestS) { bestS = sc; s.slideX = dx; s.slideZ = dz }
        }
        s.slideT = 0.35f + Random.nextFloat() * 0.25f
    }

    /** Verilen noktanın 3-9 m çevresinde, takım arkadaşlarının hedefinden uzak bir yere gider. */
    private fun botApproach(b: Fighter, x: Float, z: Float) {
        val s = b.ai ?: return
        var best = -1
        var bestS = -1e9f
        world.nodesIn(x, z, 9f) { i ->
            val n = world.nodes[i]
            val d = dist(n[0], n[1], x, z)
            if (d > 9f) return@nodesIn
            var sc = Random.nextFloat() * 5f - dist(n[0], n[1], b.x, b.z) * 0.25f - (if (d < 3f) 4f else 0f)
            for (o in fighters) {
                val q = o.ai ?: continue
                if (o !== b && o.team == b.team && o.alive && dist(n[0], n[1], q.goalX, q.goalZ) < 5f) sc -= 8f
            }
            if (sc > bestS) { bestS = sc; best = i }
        }
        s.state = B_HUNT
        s.holdT = 0f
        if (best >= 0) botGoTo(b, world.nodes[best][0], world.nodes[best][1]) else botGoTo(b, x, z)
    }

    /** Bot hedefin bir parçasını görebiliyor mu? Görünen noktanın yüksekliğini döndürür (yoksa -1). */
    private fun visiblePoint(b: Fighter, p: Fighter): Float {
        val ex = b.x
        val ey = b.eyeY
        val ez = b.z
        val pts = floatArrayOf(p.y + p.height - 0.14f, p.y + p.height * 0.68f, p.y + p.height * 0.3f)
        for (py in pts) {
            val k = p.peekAt(py)
            val x = p.x + cos(p.yaw) * k
            val z = p.z + sin(p.yaw) * k
            if (world.clear(ex, ey, ez, x, py, z) && !smoked(ex, ey, ez, x, py, z)) return py
        }
        return -1f
    }

    /** Bombayı kuracak ya da imha edecek bot, gideceği yeri sisle örter. */
    private fun botSmoke(b: Fighter) {
        val s = b.ai ?: return
        val tx: Float
        val tz: Float
        if (b.team == atkTeam && bomb.state == Bomb.CARRIED && bomb.carrier === b) {
            val site = world.sites[planSite]
            tx = (site[0] + site[2]) / 2f
            tz = (site[1] + site[3]) / 2f
        } else if (b.team != atkTeam && bomb.state == Bomb.PLANTED) {
            tx = bomb.x
            tz = bomb.z
        } else return
        val d = dist(b.x, b.z, tx, tz)
        if (d !in 6f..15f || !world.clear(b.x, b.eyeY + 0.5f, b.z, tx, 1.5f, tz)) return
        val v = 11f
        val yaw = atan2(tx - b.x, -(tz - b.z))
        b.yaw = yaw
        throwGrenade(b, yaw, 0.5f * kotlin.math.asin((9f * d / (v * v)).coerceIn(0f, 1f)), v, Weapons.SMOKE)
        s.nadeT = 5f
    }

    private fun updateBot(b: Fighter, dt: Float) {
        val s = b.ai ?: return
        if (!b.alive) {
            updateDeath(b, dt)
            return
        }
        if (b.air > 0) { botAir(b, dt); return }
        if (b.landT > 0f) { b.landT = max(0f, b.landT - dt); move(b, 0f, 0f, dt, 1f); return }
        tickWeapon(b, dt)
        if (b.blindT > 0f) { b.blindT -= dt; s.seenY = -1f }
        val diff = difficulty
        // ---- Görme: saniyede ~8 kez en yakın görünen düşman aranır ----
        s.visT -= dt
        if (s.visT <= 0f) {
            s.visT = 0.12f + Random.nextFloat() * 0.05f
            var best: Fighter? = null
            var bestD = 1e9f
            var bestY = -1f
            val eyes = if (mode != SURVIVE) 45f else if (b.weapon.scope) 85f else 58f
            // Gözü kamaşan bot kimseyi göremez
            if (b.blindT <= 0f) for (e in fighters) {
                if (e.team == b.team || !e.alive || e.air > 0 || abs(e.x - b.x) > eyes || abs(e.z - b.z) > eyes) continue
                val d = dist(b.x, b.z, e.x, e.z)
                if (d > eyes || d >= bestD) continue
                if (peace && mode == SURVIVE && e.ai != null && dist(e.x, e.z, player.x, player.z) > 45f) continue
                // Silahsız olan yalnız dibindeki silahsıza bulaşır
                if (mode == SURVIVE && b.melee && (d > 5f || !e.melee)) continue
                val ang = atan2(e.x - b.x, -(e.z - b.z))
                val inFov = abs(angDiff(ang, b.yaw)) < 1.25f || (s.state == B_FIGHT && e === s.target) || d < 2.5f
                if (!inFov) continue
                // Bir kişiye en çok üç bot birden saldırır; ötekiler kendi işine bakar
                if (mode == SURVIVE && e !== s.target && d > 14f && onto(e, b) >= 3) continue
                val y = visiblePoint(b, e)
                if (y >= 0f) { best = e; bestD = d; bestY = y }
            }
            // Sipere koşan, dibinde biri yoksa dönüp çatışmaz
            if (best != null && s.fleeT > 0f && bestD > 7f) { s.lastX = best.x; s.lastZ = best.z; s.dangerT = 7f; best = null }
            if (best != null) {
                s.fleeT = 0f
                if (s.state != B_FIGHT || s.target == null || !s.target!!.alive) {
                    s.react = floatArrayOf(0.85f, 0.55f, 0.32f)[diff] + Random.nextFloat() * 0.25f
                    s.engageT = 0f
                    s.burst = 0
                }
                s.target = best
                s.seenY = bestY
                s.state = B_FIGHT
                s.lastX = best.x
                s.lastZ = best.z
                s.lostT = 0f
            } else {
                s.seenY = -1f
            }
        }
        val tgt = s.target
        val sees = s.seenY >= 0f && tgt != null && tgt.alive
        if (sees) {
            s.lastX = tgt!!.x
            s.lastZ = tgt.z
        }

        var mx = 0f
        var mz = 0f
        var spd = 3.6f
        if (hava) botCare(b, s, dt, sees)
        val bombing = mode == BOMB && botUse(b, dt, sees) || b.healT > 0f
        if (!bombing) when (s.state) {
            B_FIGHT -> {
                s.engageT += dt
                if (!sees) {
                    s.lostT += dt
                    if (s.lostT > 0.6f || tgt == null || !tgt.alive) {
                        val won = tgt == null || !tgt.alive
                        s.target = null
                        s.seenY = -1f
                        if (won) {
                            // Vurdu: olduğu yerde kısa süre etrafı kollar, sonra başka yere geçer
                            botPickPatrol(b)
                            s.holdT = 0.6f + Random.nextFloat() * 1.4f
                            s.holdYaw = b.yaw
                        } else if (busy(b)) botPickPatrol(b)
                        else if (mode == SURVIVE && (b.hp < 60f || Random.nextFloat() < 0.5f || dist(b.x, b.z, s.lastX, s.lastZ) > 45f)) {
                            // Kovalamaz: köşeyi kollar ya da siper alır
                            if (b.hp >= 60f || !seekCover(b, s)) { s.state = B_PATROL; botGoTo(b, b.x, b.z); s.holdT = 2f + Random.nextFloat() * 3f; s.holdYaw = b.yaw; s.lookT = 0f }
                        } else botApproach(b, s.lastX, s.lastZ)
                    }
                }
                // Hedefe dön
                val ty = atan2(s.lastX - b.x, -(s.lastZ - b.z))
                b.yaw = turn(b.yaw, ty, 7f * dt)
                // Yana adım atarak çatış; bıçaklı olan üstüne koşar
                s.strafeT -= dt
                if (b.melee) botCharge(b, s, sees)
                else if (s.strafeT <= 0f) {
                    s.strafeT = 0.5f + Random.nextFloat() * 0.9f
                    s.strafe = if (Random.nextFloat() < 0.15f) 0f else if (Random.nextBoolean()) 1f else -1f
                    b.crouchWanted = diff >= 1 && b.weapon.slot == 1 && Random.nextFloat() < 0.2f
                }
                mx = cos(b.yaw) * s.strafe
                mz = sin(b.yaw) * s.strafe
                spd = 2.6f
                if (b.melee) { mx = s.slideX; mz = s.slideZ; spd = 4.2f }
                if (s.react > 0f) s.react -= dt
                // Ateş
                val w = b.weapon
                if (sees && !b.melee && s.react <= 0f && b.reloadT <= 0f) {
                    if (b.mag[b.slot] <= 0) {
                        if (b.reserve[b.slot] > 0) { startReload(b); if (mode == SURVIVE && s.coverT <= 0f && Random.nextFloat() < 0.6f) seekCover(b, s) } else if (b.strict) s.gunT = 0f else if (b.primary != null && b.slot == 1) swap(b)
                    } else if (b.cooldown <= 0f && abs(angDiff(ty, b.yaw)) < 0.3f) {
                        if (s.pause > 0f) {
                            s.pause -= dt
                        } else {
                            botAim(b, tgt!!, s.seenY, diff)
                            shoot(b, false)
                            s.burst++
                            val maxBurst = if (w.auto) 3 + Random.nextInt(4) else 1
                            if (s.burst >= maxBurst) {
                                s.burst = 0
                                s.pause = if (w.auto) 0.25f + Random.nextFloat() * 0.35f else floatArrayOf(0.5f, 0.3f, 0.15f)[diff]
                            }
                        }
                    }
                }
            }
            else -> {
                b.crouchWanted = mode == SURVIVE && s.holdT > 0f && s.dangerT > 0f
                s.nadeT -= dt
                s.hearT -= dt
                if (s.nadeT <= 0f && mode == BOMB && b.nades[Weapons.SMOKE] > 0 && b.blindT <= 0f) botSmoke(b)
                if (s.state == B_HUNT && b.nades[0] + b.nades[2] > 0 && s.nadeT <= 0f) {
                    val dd = dist(b.x, b.z, s.lastX, s.lastZ)
                    // Takım arkadaşı o tarafta değilse bomba atar
                    val friendNear = fighters.any { it !== b && it.team == b.team && it.alive && dist(it.x, it.z, s.lastX, s.lastZ) < 6f }
                    if (dd in 5f..17f && !friendNear && Random.nextFloat() < 0.5f) {
                        // Yay biçimli atış: menzile göre açı
                        val v = 12f
                        val sn = (12f * dd / (v * v)).coerceIn(0f, 1f)
                        val ang = 0.5f * kotlin.math.asin(sn) + 0.08f
                        val yawT = atan2(s.lastX - b.x, -(s.lastZ - b.z))
                        b.yaw = yawT
                        throwGrenade(b, yawT + (Random.nextFloat() - 0.5f) * 0.15f, ang, v, if (b.nades[2] > 0 && (b.nades[0] == 0 || Random.nextFloat() < 0.6f)) 2 else 0)
                    }
                    s.nadeT = 6f + Random.nextFloat() * 8f
                }
                spd = if (s.fleeT > 0f) 3.7f else if (s.state == B_HUNT) 3.8f else 3.1f
                if (s.fleeT > 0f) s.fleeT -= dt
                if (s.slideT > 0f) {
                    // Köşeye sıkıştı: açık yöne sıyrılır, sonra yolunu yeniden çizer
                    s.slideT -= dt
                    mx = s.slideX
                    mz = s.slideZ
                    if (s.slideT <= 0f) {
                        if (s.stuckN >= 2) { s.stuckN = 0; botPickPatrol(b) } else botGoTo(b, s.goalX, s.goalZ)
                    }
                } else if (s.holdT > 0f) {
                    // Bekler ve bir yönü kollar: yavaşça sağa sola bakar
                    s.holdT -= dt
                    s.lookT += dt
                    b.yaw = turn(b.yaw, s.holdYaw + sin(s.lookT * 1.3f) * 0.6f, 3.2f * dt)
                    if (b.mag[b.slot] < b.weapon.mag * 2 / 3) startReload(b)
                } else {
                    val goal = botNextPoint(b)
                    if (goal == null && s.fleeT > 0f) {
                        // Siperde: çömelir, tehdidin geldiği yönü kollar
                        s.fleeT = 0f
                        b.crouchWanted = true
                        s.holdT = 2f + Random.nextFloat() * 3f
                        s.holdYaw = atan2(s.lastX - b.x, -(s.lastZ - b.z))
                        s.lookT = 0f
                    } else if (goal == null) {
                        // Vardı: yeni hedef seçer, bazen önce köşeyi kollar
                        botPickPatrol(b)
                        s.stuckN = 0
                        if (mode == BOMB && !busy(b)) {
                            s.holdT = 2.5f + Random.nextFloat() * 4f
                            s.holdYaw = if (bomb.state == Bomb.PLANTED && Random.nextFloat() < 0.5f) atan2(bomb.x - b.x, -(bomb.z - b.z)) else openYaw(b)
                            s.lookT = 0f
                        } else if (mode != BOMB && Random.nextFloat() < (if (ffa) 0.3f else 0.6f)) {
                            s.holdT = 0.8f + Random.nextFloat() * 2.2f
                            s.holdYaw = openYaw(b)
                            s.lookT = 0f
                        }
                    } else {
                        val dx = goal[0] - b.x
                        val dz = goal[1] - b.z
                        val len = sqrt(dx * dx + dz * dz).coerceAtLeast(0.001f)
                        mx = dx / len
                        mz = dz / len
                        b.yaw = turn(b.yaw, atan2(dx, -dz), 6f * dt)
                        if (b.mag[b.slot] < b.weapon.mag / 3) startReload(b)
                    }
                }
            }
        }
        // Dünya koordinatında hareket: move() bakış yönüne göre çevirdiği için burada doğrudan hız verilir
        val target = if (b.crouchWanted) 1f else 0f
        b.crouch += (target - b.crouch) * min(1f, dt * 8f)
        // Büyük adada çatışmıyorken onlar da koşar
        val sp = spd * (if (hava && b.ai?.state != B_FIGHT) (if (mode == SURVIVE) 1.4f else 1.25f) else 1f) * b.weapon.speed * (1f - 0.55f * b.crouch) * (1f - 0.28f * b.limp) * (if (b.blindT > 0f) 0.35f else 1f)
        b.vx += (mx * sp - b.vx) * min(1f, 10f * dt)
        b.vz += (mz * sp - b.vz) * min(1f, 10f * dt)
        if (mode == DROP || mode == SURVIVE && s.state == B_FIGHT) {
            // Çatışırken gaza doğru kaymaz
            val rr = dist(b.x, b.z, zone.x, zone.z)
            if (rr > zone.r - 2.5f) { b.vx += (zone.x - b.x) / rr * 9f * dt * sp; b.vz += (zone.z - b.z) / rr * 9f * dt * sp }
        }
        val px = b.x
        val pz = b.z
        moveBody(b, dt)
        val moved = dist(px, pz, b.x, b.z)
        b.walkPhase += moved * 2.2f
        if (s.state == B_FIGHT && moved < 0.2f * dt * sp && (mx != 0f || mz != 0f)) s.strafe = -s.strafe
        if (s.state != B_FIGHT && (mx != 0f || mz != 0f)) {
            s.stuckT = if (moved < 0.3f * dt) s.stuckT + dt else 0f
            // Yürüyor ama bir yere varmıyorsa (köşede, noktanın çevresinde dönüyorsa) sıyrılıp yolunu yeniden çizer
            s.orbT += dt
            if (s.orbT > 2f) { if (dist(b.x, b.z, s.orbX, s.orbZ) < 0.9f) s.stuckT = 9f; s.orbT = 0f; s.orbX = b.x; s.orbZ = b.z }
            if (s.stuckT > 0.8f) {
                s.stuckT = 0f
                s.stuckN++
                botSlide(b)
            }
        }
        // Ayak sesi: yakındakilerin nereden geldiğini duyarsın
        if (b.speedNow > 2.2f && b.crouch < 0.5f) {
            b.stepDist += moved
            if (b.stepDist > 1.38f) {
                b.stepDist = 0f
                val dToP = earDist(b.x, b.z)
                if (dToP < 45f) {
                    val on = world.under(b.x, b.z, b.y)
                    if (dToP < 20f) sounds.step((1f - dToP / 20f) * 0.9f, on)
                    fx.kick(b.x, b.y, b.z, b.vx * 0.2f, b.vz * 0.2f, on)
                }
            }
        }
    }

    /** Bıçaklı bot: hedefe yoldan dolaşarak koşar, dibine gelince saplar. Gideceği yönü slideX/slideZ'ye yazar. */
    private fun botCharge(b: Fighter, s: Brain, sees: Boolean) {
        b.crouchWanted = false
        val d = dist(b.x, b.z, s.lastX, s.lastZ)
        if (s.strafeT <= 0f) { s.strafeT = 0.5f; botGoTo(b, s.lastX, s.lastZ) }
        val n = botNextPoint(b) ?: floatArrayOf(s.lastX, s.lastZ)
        val l = dist(b.x, b.z, n[0], n[1])
        val go = l > 0.05f && !(sees && d < 0.9f)
        s.slideX = if (go) (n[0] - b.x) / l else 0f
        s.slideZ = if (go) (n[1] - b.z) / l else 0f
        if (sees && d < 1.6f && b.cooldown <= 0f && s.react <= 0f) {
            b.cooldown = floatArrayOf(1.2f, 0.9f, 0.7f)[difficulty]
            if (b.slot == 3) { b.punchT = PUNCH; b.punchR = !b.punchR; b.guardT = 2.4f }
            stab(b)
        }
    }

    private fun botNextPoint(b: Fighter): FloatArray? {
        val s = b.ai ?: return null
        while (s.pathI < s.path.size) {
            val n = world.nodes[s.path[s.pathI]]
            // Düğüme iyice yanaşmadan dönerse köşeye sürtüp takılır
            if (dist(n[0], n[1], b.x, b.z) < (if (s.pathI == s.path.size - 1) 0.5f else 0.22f)) {
                s.pathI++
                continue
            }
            // Sonraki düğüme doğrudan gidilebiliyorsa bunu atla
            if (s.pathI + 1 < s.path.size) {
                val m = world.nodes[s.path[s.pathI + 1]]
                if (dist(n[0], n[1], b.x, b.z) < 1.2f && world.straight(b.x, b.z, m[0], m[1])) {
                    s.pathI++
                    continue
                }
            }
            return n
        }
        if (dist(s.goalX, s.goalZ, b.x, b.z) > 0.5f) return floatArrayOf(s.goalX, s.goalZ)
        return null
    }

    /** Botun nişanı: zorluk, mesafe, hedefin hareketi ve çatışma süresine göre sapar. */
    private fun botAim(b: Fighter, p: Fighter, py: Float, diff: Int) {
        val s = b.ai ?: return
        val head = diff == 2 && Random.nextFloat() < 0.3f
        val ty = if (head) p.y + p.height - 0.14f else py
        val side = p.peekAt(ty)
        var dx = p.x + cos(p.yaw) * side - b.x
        var dz = p.z + sin(p.yaw) * side - b.z
        val dy = ty - b.eyeY
        var h = sqrt(dx * dx + dz * dz)
        // Uzaktaki koşanın önüne nişan alır; merminin düşeceği kadar yukarı kaldırır
        val fall = if (hava && b.weapon.pellets == 1 && !b.melee) Weapons.dropAngle(b.weapon, h) else 0f
        if (hava && h > LEG) { val t = (h - LEG) / Weapons.muzzle(b.weapon); dx += p.vx * t; dz += p.vz * t; h = sqrt(dx * dx + dz * dz) }
        val baseErr = floatArrayOf(3.2f, 2.1f, 1.3f)[diff]
        val moveErr = (p.speedNow / 4.3f) * 1.5f
        val settle = (1.6f - s.engageT * 0.6f).coerceIn(0.4f, 1.6f)
        val err = Math.toRadians(((baseErr + moveErr) * settle).toDouble()).toFloat()
        s.aimYaw = atan2(dx, -dz) + (Random.nextFloat() - 0.5f) * 2f * err
        s.aimPitch = atan2(dy, h) + fall + (Random.nextFloat() - 0.5f) * 2f * err * 0.7f
        // Bot kendi silahının sapmasını da taşır; burada ayrıca eklenmesin diye ısıyı sıfırla
        b.spreadHeat = min(b.spreadHeat, 1.5f)
    }

    private fun angDiff(a: Float, b: Float): Float {
        var d = a - b
        while (d > PI) d -= (2 * PI).toFloat()
        while (d < -PI) d += (2 * PI).toFloat()
        return d
    }

    private fun turn(cur: Float, target: Float, maxStep: Float): Float {
        val d = angDiff(target, cur)
        return cur + d.coerceIn(-maxStep, maxStep)
    }

    /** Hareket etmiyorken bile silah sallanması için. */
    val spreadNow get() = spreadDeg(player)

    // ================= Aynı Wi-Fi'de oyun =================
    // Her telefon kendi oyuncusunu yürütür ve kendi atışını hesaplar. Canı, botları, roundları, yerdeki eşyayı ve bombayı
    // odayı kuran telefon yönetir; olayları sırayla herkese bildirir, herkes aynı olayı kendi gözünden (kendi takımı 0) oynatır.

    val net = Net()
    /** 0: tek kişilik, 1: odayı kuran, 2: katılan. */
    @Volatile var nm = 0
        private set
    /** Herkesin haritası yüklenene kadar beklenir. */
    @Volatile var netWait = false
        private set
    /** Odayı kurandan bir süredir ses yok. */
    @Volatile var netQuiet = false
        private set
    private var roster: List<Seat> = emptyList()
    private val byNid = arrayOfNulls<Fighter>(Net.MAX)
    /** Kuranın gözünde 2. takımdayım: takım numaraları ters çevrilir. */
    private var flip = false
    private var ghost = false
    private var ghostYaw = 0f
    private var ghostPitch = 0f
    private var giving = false
    private var selfLoaded = false
    private var waitT = 0f
    private var tickT = 0f
    private var quietT = 0f
    private var dropId = 0
    private val loaded = HashSet<Int>()
    private val readySet = HashSet<Int>()
    private val toldDrops = HashMap<Int, Drop>()
    private val toldMeds = HashMap<Med, FloatArray>()
    private val medIds = HashMap<Med, Int>()
    private val medById = HashMap<Int, Med>()
    private var medId = 0
    private val st = NetState()

    private fun who(d: java.io.DataInputStream) = byNid.getOrNull(d.readUnsignedByte())
    private fun side(t: Int) = if (flip) 1 - t else t

    /** Maçtaki yerleri kurar: kendi oyuncum hep başta ve hep 0. takımdadır. */
    private fun seatAll() {
        byNid.fill(null)
        val mine = roster.firstOrNull { it.owner == net.myId } ?: return
        flip = !ffa && mine.team == 1
        for ((i, s) in roster.withIndex()) {
            val f = if (s === mine) player else Fighter()
            f.nid = i
            f.owner = s.owner
            byNid[i] = f
            if (f === player) continue
            f.net = nm == 2 || s.owner > 0 && s.owner in net.guests
            if (!f.net) f.ai = Brain()
            f.team = if (ffa) fighters.size else side(s.team)
            fighters.add(f)
        }
    }

    private fun prepare(m: Msg) {
        val b = Lobby.read(m.d)
        if (phase != MENU) command(Input.TO_MENU)
        nm = if (net.role == Net.HOST) 1 else 2
        roster = b.seats
        wantMode = b.mode
        wantMap = b.map
        teamSize = b.size
        difficulty = b.diff
        netWait = true
        selfLoaded = false
        loaded.clear()
        waitT = 0f
        quietT = 0f
        loadDiff = -1
        loading = 4
    }

    /** Maçtan menüye dönerken: kuran odayı lobiye alır, maç bitmeden çıkan katılan odadan ayrılır. */
    private fun netQuit() {
        val was = nm
        nm = 0
        flip = false
        netWait = false
        netQuiet = false
        player.net = false
        if (was == 1) net.toLobby() else if (was == 2 && phase != MATCH_END && net.playing) net.leave()
    }

    private fun ready() {
        if (nm == 2) { net.send(Net.pack(Net.READY)); showMsg("Diğerleri bekleniyor"); return }
        readySet.add(0)
        allReady()
        if (phase == BUY) showMsg("Diğerleri bekleniyor")
    }

    private fun allReady() { if (phase == BUY && 0 in readySet && net.guests.all { it in readySet }) goLive() }

    /** Gelen iletileri sırayla uygular; harita yüklenirken bekletir. */
    private fun hearNet() {
        while (true) {
            if (loading > 0 || netWait && !mapReady) return
            val m = net.inbox.poll() ?: return
            try { hear(m) } catch (e: java.io.IOException) {}
        }
    }

    private fun hear(m: Msg) {
        val d = m.d
        if (m.type == Net.START) { prepare(m); return }
        if (nm == 0) return
        if (nm == 1) { hearGuest(m, d); return }
        quietT = 0f
        when (m.type) {
            Net.LOST -> { net.leave(); command(Input.TO_MENU) }
            Net.TO_LOBBY -> if (phase != MATCH_END) command(Input.TO_MENU)
            Net.ROUND -> hearRound(d)
            else -> if (phase == BUY || phase == LIVE || phase == ROUND_END) hearHost(m, d)
        }
    }

    // ---- Odayı kurana gelenler ----

    private fun hearGuest(m: Msg, d: java.io.DataInputStream) {
        when (m.type) {
            Net.LOADED -> { loaded.add(m.from); return }
            Net.LOST -> { botInstead(m.from); allReady(); return }
        }
        if (m.from == 0 || phase == MENU || phase == MATCH_END) return
        val f = fighters.firstOrNull { it.net && it.owner == m.from } ?: return
        when (m.type) {
            Net.READY -> { readySet.add(m.from); allReady() }
            Net.STATE -> {
                st.read(d)
                if (st.life != (f.life and 255) || !f.alive) return
                if (st.air == 0 && f.air > 0) f.protT = Hava.LAND_PROTECT
                follow(f, st)
                f.bag = st.bag
                netLook(f, st)
                for (i in 0..2) f.meds[i] = st.meds[i]
                val busy = st.has(NetState.USE) && (bomb.state == Bomb.CARRIED && bomb.carrier === f || bomb.state == Bomb.PLANTED && f.team != atkTeam)
                if (busy) { if (bomb.user == null) { bomb.user = f; bomb.useT = 0f } } else if (bomb.user === f) bomb.user = null
            }
            Net.SHOT -> { d.readUnsignedByte(); val y = NetState.num(d.readFloat()); val p = NetState.num(d.readFloat()); net.send(shotMsg(f, y, p), m.from); replay(f, y, p) }
            Net.NADE -> { val g = readNade(d, f) ?: return; grenades.add(g); net.send(nadeMsg(g), m.from) }
            Net.HIT -> {
                val o = who(d) ?: return
                val dmg = NetState.num(d.readFloat()).coerceIn(0f, 400f)
                val head = d.readBoolean()
                val part = d.readUnsignedByte().coerceIn(1, 3)
                val px = NetState.num(d.readFloat())
                val pz = NetState.num(d.readFloat())
                if (phase == LIVE && o !== f && o.team != f.team) damage(o, dmg, f, head, false, px, pz, part)
            }
            Net.BOMB_REQ -> {
                val plant = d.readUnsignedByte() == 1
                if (phase != LIVE || !f.alive) return
                if (plant && bomb.state == Bomb.CARRIED && bomb.carrier === f) plantBomb(f)
                if (!plant && bomb.state == Bomb.PLANTED && f.team != atkTeam) defuseBomb(f)
            }
            Net.TAKE -> {
                val id = d.readInt()
                val g = drops.firstOrNull { it.id == id } ?: return
                drops.remove(g)
                net.sendTo(m.from, Net.pack(Net.GIVE) { o -> o.writeByte(NetState.code(g.w)); o.writeShort(g.mag); o.writeShort(g.reserve); o.writeByte(g.optic) })
            }
            Net.DROP_REQ -> readDrop(d)?.let { it.id = 0; drops.add(it); trimDrops() }
            Net.DROP_SET -> { val id = d.readInt(); drops.firstOrNull { it.id == id }?.let { it.mag = d.readShort().toInt(); it.reserve = d.readShort().toInt() } }
            Net.HEALED -> { val k = d.readUnsignedByte(); if (k in 0..2 && f.alive) cured(f, k) }
            Net.CRATE_REQ -> openCrate(f)
        }
    }

    /** Ayrılan oyuncunun askerini bot sürdürür. */
    private fun botInstead(id: Int) {
        val f = fighters.firstOrNull { it.net && it.owner == id } ?: return
        f.net = false
        f.owner = -1
        f.ai = Brain()
        f.x = f.tx.takeIf { f.alive && f.air == 0 } ?: f.x
        f.z = f.tz.takeIf { f.alive && f.air == 0 } ?: f.z
        if (bomb.user === f) bomb.user = null
        freshBrain(f)
        f.ai!!.dropX = Hava.CX
        f.ai!!.dropZ = Hava.CZ
        if (phase != MENU && phase != MATCH_END) showMsg("${f.name} oyundan ayrıldı, yerine bot geçti")
        if (phase == LIVE && f.alive && f.air == 0) botPickPatrol(f)
    }

    // ---- Katılana gelenler ----

    private fun hearRound(d: java.io.DataInputStream) {
        val r = d.readUnsignedByte()
        if (r == 1) startMatch(difficulty) else { if (phase == MENU || phase == MATCH_END) return; round = r - 1; startRound() }
        netWait = false
        val site = d.readUnsignedByte()
        val c = d.readByte().toInt()
        val angle = d.readFloat()
        planSite = site.coerceIn(0, 1)
        if (mode == BOMB) bomb.carrier = byNid.getOrNull(c)
        if (mode == DROP) lift.launch(Hava.CX, Hava.CZ, angle, Hava.GAS_R + 8f, Hava.GAS_R + 160f)
        repeat(d.readUnsignedByte()) {
            val f = who(d)
            val life = d.readUnsignedByte()
            val x = d.readFloat()
            val y = d.readFloat()
            val z = d.readFloat()
            val yaw = d.readFloat()
            if (f != null) { f.life = life; f.x = x; f.y = y; f.z = z; f.yaw = yaw; still(f) }
        }
        drops.clear()
        meds.clear()
        medById.clear()
        if (mode == DROP) tpReset()
    }

    private fun still(f: Fighter) {
        f.tx = f.x
        f.ty = f.y
        f.tz = f.z
        f.tyaw = f.yaw
        f.tpitch = f.pitch
        f.tAge = 0f
        f.wasRel = false
        f.airYaw = f.yaw
    }

    private fun hearHost(m: Msg, d: java.io.DataInputStream) {
        when (m.type) {
            Net.SNAP -> hearSnap(d)
            Net.SHOT -> { val f = who(d) ?: return; val y = NetState.num(d.readFloat()); val p = NetState.num(d.readFloat()); if (f.net) replay(f, y, p) }
            Net.NADE -> { val f = who(d) ?: return; readNade(d, f)?.let { grenades.add(it) } }
            Net.HURT -> {
                val f = who(d) ?: return
                val from = who(d) ?: return
                val hurt = d.readFloat()
                val left = d.readFloat()
                val k = d.readUnsignedByte()
                val part = d.readUnsignedByte()
                val px = d.readFloat()
                val pz = d.readFloat()
                if (f.alive) wound(f, hurt, left, from, k and 1 != 0, k and 2 != 0, px, pz, part, k and 4 != 0)
            }
            Net.SPAWN -> {
                val f = who(d) ?: return
                val life = d.readUnsignedByte()
                val x = d.readFloat()
                val y = d.readFloat()
                val z = d.readFloat()
                val yaw = d.readFloat()
                rise(f)
                f.respT = 0f
                f.life = life
                f.x = x
                f.y = y
                f.z = z
                f.yaw = yaw
                still(f)
                if (f === player) tpReset()
            }
            Net.END -> {
                val k = d.readUnsignedByte()
                val w = d.readUnsignedByte()
                if (phase != LIVE) return
                if (k == 2) { byNid.getOrNull(w)?.let { endSolo(it) }; return }
                val win = if (w == 0) 0 else side(w - 1) + 1
                val end = if (win == 1) "Round sizin." else if (win == 2) "Round rakibin." else "Berabere"
                endRound(win, if (k == 0) end else if (mode == BOMB) "Süre doldu, bomba kurulamadı! $end" else "Süre doldu! " + when (win) { 1 -> "Canı fazla olan kazandı: ${if (teamSize == 1) "SEN" else "TAKIMIN"}"; 2 -> "Canı fazla olan kazandı: RAKİP"; else -> "Berabere" })
            }
            Net.BOMB -> {
                val s = d.readUnsignedByte()
                val f = who(d) ?: return
                val x = d.readFloat()
                val y = d.readFloat()
                val z = d.readFloat()
                val yaw = d.readFloat()
                if (phase != LIVE) return
                when (s) {
                    Bomb.PLANTED -> { bomb.state = Bomb.CARRIED; plantBomb(f) }
                    Bomb.DEFUSED -> { bomb.state = Bomb.PLANTED; defuseBomb(f) }
                    Bomb.DROPPED -> if (bomb.state != Bomb.DROPPED) dropBomb(f)
                    Bomb.CARRIED -> if (bomb.carrier !== f) takeBomb(f)
                }
                if (s == Bomb.PLANTED || s == Bomb.DROPPED) { bomb.x = x; bomb.y = y; bomb.z = z; bomb.yaw = yaw; if (s == Bomb.PLANTED) bomb.site = max(0, siteAt(x, z)) }
            }
            Net.BOOM -> {
                val l = ArrayList<Pair<Fighter, Float>>()
                repeat(d.readUnsignedByte()) { val f = who(d); val h = d.readFloat(); if (f != null && f.alive) l.add(f to h) }
                if (phase == LIVE) { bomb.state = Bomb.PLANTED; boom(l) }
            }
            Net.DROP_ADD -> readDrop(d)?.let { drops.add(it) }
            Net.DROP_DEL -> { val id = d.readInt(); drops.removeAll { it.id == id } }
            Net.DROP_SET -> { val id = d.readInt(); drops.firstOrNull { it.id == id }?.let { it.mag = d.readShort().toInt(); it.reserve = d.readShort().toInt() } }
            Net.GIVE -> {
                val w = NetState.gun(d.readUnsignedByte()) ?: return
                val a = d.readShort().toInt()
                val r = d.readShort().toInt()
                val o = d.readByte().toInt()
                if (player.alive && phase == LIVE) takeGun(w, a, r, o)
            }
            Net.MED -> {
                val id = d.readShort().toInt()
                val kind = d.readUnsignedByte()
                val once = d.readBoolean()
                val x = d.readFloat()
                val y = d.readFloat()
                val z = d.readFloat()
                val wait = d.readBoolean()
                val q = medById.getOrPut(id) { Med(kind.coerceIn(0, 14), x, y, z, once).also { meds.add(it) } }
                q.x = x
                q.y = y
                q.z = z
                q.wait = if (wait) 999f else 0f
            }
            Net.MED_DEL -> medById.remove(d.readShort().toInt())?.let { meds.remove(it) }
            Net.PICKUP -> { val f = who(d) ?: return; getMed(f, d.readUnsignedByte().coerceIn(0, 14)) }
            Net.CARGO -> { val n = d.readUnsignedShort(); val a = d.readFloat(); if (mode == DROP && n < world.nodes.size) sendCargo(n, a) }
            Net.CRATE -> { val f = who(d) ?: return; val w = NetState.gun(d.readUnsignedByte()) ?: return; openCrate(f, w) }
        }
    }

    private fun hearSnap(d: java.io.DataInputStream) {
        val ph = d.readUnsignedByte()
        val t = d.readFloat()
        val a = d.readUnsignedByte()
        val b = d.readUnsignedByte()
        val user = byNid.getOrNull(d.readByte().toInt())
        if (ph == LIVE && phase == BUY) goLive()
        if (ph == phase) {
            if (ph != ROUND_END) { if (abs(phaseT - t) > 0.25f) phaseT = t }
            pScore = if (flip) b else a
            bScore = if (flip) a else b
            if (bomb.state == Bomb.PLANTED) bomb.fuse = t
        }
        if (useT <= 0f && bomb.user !== user) { bomb.user = if (user === player) null else user; bomb.useT = 0f }
        repeat(d.readUnsignedByte()) {
            st.read(d)
            val f = byNid.getOrNull(st.nid)
            if (f != null && st.life == (f.life and 255) && f.alive) {
                if (st.hp > 0f) f.hp = st.hp
                f.protT = if (st.has(NetState.PROT)) max(f.protT.coerceAtMost(3f), 0.2f) else 0f
                if (f === player) {
                    if (st.helmet < f.helmet && st.helmetHp <= 0f) noteMed("Kaskın kırıldı!")
                    if (st.vest < f.vest && st.vestHp <= 0f) noteMed("Yeleğin parçalandı!")
                }
                f.helmet = st.helmet
                f.vest = st.vest
                f.helmetHp = st.helmetHp
                f.vestHp = st.vestHp
                if (f.net) { f.bag = st.bag; netLook(f, st); follow(f, st) }
            }
        }
    }

    // ---- Ağdaki savaşçının hareketi ----

    private fun follow(f: Fighter, s: NetState) {
        val v = s.v
        f.tx = v[0]
        f.ty = v[1]
        f.tz = v[2]
        f.tyaw = v[3]
        f.tpitch = v[4].coerceIn(-1.45f, 1.45f)
        f.vx = v[5]
        f.vy = v[6]
        f.vz = v[7]
        f.tAge = 0f
        if (dist(f.x, f.z, f.tx, f.tz) > 5f || abs(f.y - f.ty) > 6f) { f.x = f.tx; f.y = f.ty; f.z = f.tz; f.yaw = f.tyaw }
        f.onGround = s.has(NetState.GROUND)
        f.hop = s.has(NetState.HOP)
        f.crouchWanted = s.has(NetState.CROUCH)
        f.proneWanted = s.has(NetState.PRONE)
        f.peekWant = s.peek.toFloat()
        // Havadan yere, uçaktan paraşüte geçişler
        if (s.air == Hava.GROUND && f.air > 0) {
            f.air = Hava.GROUND
            f.landT = Hava.LAND_T
            f.held = Weapons.fist
            f.clip = ""
            val a = 0.4f * (1f - earDist(f.x, f.z) / 20f)
            if (a > 0.03f) { sounds.step(a); sounds.thud(a * 1.8f) }
        } else if (s.air == Hava.CHUTE && f.air != Hava.CHUTE) openChute(f)
        else f.air = s.air
        if (s.air > 0) { f.open = s.sky[0]; f.airYaw = s.sky[1]; f.leanF = s.sky[2]; f.leanR = s.sky[3]; f.tilt = s.sky[4]; f.dive = s.sky[5] }
        f.primary = s.primary
        f.sidearm = s.sidearm?.takeIf { it !== Weapons.pistol }
        f.slot = if (s.slot == 1 && f.primary == null) 0 else s.slot
        for (i in 0..1) { f.fit[i] = s.fit[i]; f.mag[i] = s.mag[i]; f.reserve[i] = s.reserve[i] }
        val rel = s.has(NetState.RELOAD)
        if (rel && !f.wasRel) { f.reloadT = f.weapon.reload; f.reloadStage = 0 }
        if (!rel) f.reloadT = 0f
        f.wasRel = rel
        if (s.heal >= 0 && s.heal != f.healKind) {
            f.healKind = s.heal
            f.healT = Hava.MED_TIME[s.heal]
            f.reloadT = 0f
        } else if (s.heal < 0 && f.healKind >= 0) stopHeal(f)
    }

    /** Ağdan gelen yerler arasında akıcı yürütür: son hızla biraz ileri tahmin eder. */
    private fun updateRemote(f: Fighter, dt: Float) {
        if (!f.alive) { updateDeath(f, dt); return }
        if (f.air == Hava.IN_PLANE) { f.x = lift.x; f.y = lift.y - 0.6f; f.z = lift.z; return }
        f.tAge += dt
        if (f.emote >= 0) f.emoteT += dt
        val a = min(f.tAge, 0.16f)
        val k = min(1f, dt * 15f)
        val x0 = f.x
        val z0 = f.z
        f.x += (f.tx + f.vx * a - f.x) * k
        f.z += (f.tz + f.vz * a - f.z) * k
        f.y += (f.ty + (if (f.onGround) 0f else f.vy * a) - f.y) * k
        f.yaw += angDiff(f.tyaw, f.yaw) * k
        f.pitch += (f.tpitch - f.pitch) * k
        if (f.air > 0) f.peek = 0f else peekTo(f, dt)
        f.crouch += ((if (f.crouchWanted) 1f else 0f) - f.crouch) * min(1f, dt * 10f)
        lie(f, dt)
        // Uzun süre haber yoksa yerinde durur
        if (f.tAge > 0.4f) { f.vx = 0f; f.vz = 0f }
        if (f.air > 0) return
        if (f.landT > 0f) { f.landT = max(0f, f.landT - dt); return }
        tickWeapon(f, dt)
        if (bomb.user === f) useSound(f, bomb.useT, bomb.useT + dt, bomb.state == Bomb.CARRIED)
        crawlSound(f, dt)
        if (f.speedNow > 2.2f && f.crouch < 0.5f && f.onGround) {
            f.stepDist += dist(f.x, f.z, x0, z0)
            if (f.stepDist > 1.5f) { f.stepDist = 0f; val q = earDist(f.x, f.z); if (q < 20f) sounds.step((1f - q / 20f) * 0.9f, world.under(f.x, f.z, f.y)) }
        }
    }

    /** Başkasının atışını burada da gösterir: ses, alev, iz; hasar vermez. */
    private fun replay(f: Fighter, yaw: Float, pitch: Float) {
        if (!f.alive || f.air > 0 || f.melee || phase != LIVE) return
        ghost = true
        ghostYaw = yaw
        ghostPitch = pitch
        shoot(f, false)
        ghost = false
    }

    // ---- Gönderilenler ----

    private fun shotMsg(f: Fighter, yaw: Float, pitch: Float) = Net.pack(Net.SHOT) { it.writeByte(f.nid); it.writeFloat(yaw); it.writeFloat(pitch) }
    private fun tellShot(f: Fighter, yaw: Float, pitch: Float) = net.send(shotMsg(f, yaw, pitch))

    private fun nadeMsg(g: Grenade) = Net.pack(Net.NADE) { o ->
        if (nm == 1) o.writeByte(g.owner.nid)
        o.writeByte(g.kind)
        for (v in floatArrayOf(g.x, g.y, g.z, g.vx, g.vy, g.vz, g.fuse)) o.writeFloat(v)
    }

    private fun readNade(d: java.io.DataInputStream, f: Fighter): Grenade? {
        val k = d.readUnsignedByte()
        val v = FloatArray(7) { NetState.num(d.readFloat()) }
        if (k > 2) return null
        return Grenade(v[0], v[1], v[2], v[3], v[4], v[5], f, k).also { it.fuse = v[6].coerceIn(0f, FUSE); it.told = true }
    }

    private fun putDrop(o: java.io.DataOutputStream, d: Drop) {
        o.writeInt(d.id); o.writeByte(NetState.code(d.w)); o.writeShort(d.mag); o.writeShort(d.reserve); o.writeByte(d.optic)
        for (v in floatArrayOf(d.x, d.y, d.z, d.yaw, d.vx, d.vy, d.vz, d.spin, d.side, d.roll)) o.writeFloat(v)
    }

    private fun readDrop(d: java.io.DataInputStream): Drop? {
        val id = d.readInt()
        val w = NetState.gun(d.readUnsignedByte())
        val mag = d.readShort().toInt()
        val res = d.readShort().toInt()
        val opt = d.readByte().toInt().coerceIn(-1, 5)
        val v = FloatArray(10) { NetState.num(d.readFloat()) }
        if (w == null) return null
        return Drop(w, v[0], v[1], v[2], v[3], mag, res).also { it.id = id; it.optic = opt; it.vx = v[4]; it.vy = v[5]; it.vz = v[6]; it.spin = v[7]; it.side = v[8]; it.roll = v[9] }
    }

    private fun tellBomb(s: Int, f: Fighter) {
        if (nm != 1) return
        net.send(Net.pack(Net.BOMB) { it.writeByte(s); it.writeByte(f.nid); it.writeFloat(bomb.x); it.writeFloat(bomb.y); it.writeFloat(bomb.z); it.writeFloat(bomb.yaw) })
    }

    private fun tellRound() {
        readySet.clear()
        toldDrops.clear()
        toldMeds.clear()
        medIds.clear()
        for (f in fighters) { f.life++; still(f) }
        net.send(Net.pack(Net.ROUND) { o ->
            o.writeByte(round)
            o.writeByte(planSite)
            o.writeByte(bomb.carrier?.nid ?: -1)
            o.writeFloat(lift.yaw)
            o.writeByte(fighters.size)
            for (f in fighters) { o.writeByte(f.nid); o.writeByte(f.life); o.writeFloat(f.x); o.writeFloat(f.y); o.writeFloat(f.z); o.writeFloat(f.yaw) }
        })
    }

    private fun tellSpawn(f: Fighter) {
        f.life++
        still(f)
        net.send(Net.pack(Net.SPAWN) { o -> o.writeByte(f.nid); o.writeByte(f.life); o.writeFloat(f.x); o.writeFloat(f.y); o.writeFloat(f.z); o.writeFloat(f.yaw) })
    }

    /** Karenin sonunda: atılan bombalar hemen, yerler ve eşyalar saniyede 25 kez bildirilir. */
    private fun tellNet(dt: Float) {
        if (nm == 0) return
        if (netWait) { waitAll(dt); return }
        if (nm == 2) {
            quietT += dt
            netQuiet = quietT > 3f && phase != MATCH_END
            if (quietT > 25f && phase != MATCH_END) { net.leave(); net.error = "Odayı kuran telefon cevap vermiyor"; command(Input.TO_MENU); return }
        }
        if (phase != BUY && phase != LIVE && phase != ROUND_END) return
        for (g in grenades) if (!g.told) { g.told = true; net.send(nadeMsg(g)) }
        tickT += dt
        if (tickT < 0.04f) return
        tickT = if (tickT > 0.08f) 0f else tickT - 0.04f
        if (nm == 2) { net.send(Net.pack(Net.STATE) { st.of(player, useT > 0f); st.write(it) }); return }
        net.send(Net.pack(Net.SNAP) { o ->
            o.writeByte(phase); o.writeFloat(phaseT); o.writeByte(pScore); o.writeByte(bScore)
            o.writeByte(bomb.user?.takeIf { bomb.state == Bomb.CARRIED || bomb.state == Bomb.PLANTED }?.nid ?: -1)
            o.writeByte(fighters.size)
            for (f in fighters) { st.of(f, false); st.write(o) }
        })
        tellThings()
    }

    /** Yerdeki silahlar ve malzemeler: yalnız değişenler. */
    private fun tellThings() {
        for (d in drops) if (d.id == 0) { d.id = ++dropId; d.told = d.mag + d.reserve; toldDrops[d.id] = d; net.send(Net.pack(Net.DROP_ADD) { o -> putDrop(o, d) }) }
            else if (d.told != d.mag + d.reserve) { d.told = d.mag + d.reserve; net.send(Net.pack(Net.DROP_SET) { o -> o.writeInt(d.id); o.writeShort(d.mag); o.writeShort(d.reserve) }) }
        if (toldDrops.size > drops.size) for (id in toldDrops.keys.toList()) if (drops.none { it.id == id }) { toldDrops.remove(id); net.send(Net.pack(Net.DROP_DEL) { o -> o.writeInt(id) }) }
        if (mode != DROP) return
        for (m in meds) {
            val w = if (m.wait > 0f) 1f else 0f
            val t = toldMeds[m]
            if (t != null && t[0] == m.x && t[1] == m.z && t[2] == w) continue
            toldMeds[m] = floatArrayOf(m.x, m.z, w)
            val id = medIds.getOrPut(m) { ++medId and 0x7fff }
            net.send(Net.pack(Net.MED) { o -> o.writeShort(id); o.writeByte(m.kind); o.writeBoolean(m.once); o.writeFloat(m.x); o.writeFloat(m.y); o.writeFloat(m.z); o.writeBoolean(w > 0f) })
        }
        if (toldMeds.size > meds.size) for (m in toldMeds.keys.toList()) if (m !in meds) { toldMeds.remove(m); val id = medIds.remove(m) ?: continue; net.send(Net.pack(Net.MED_DEL) { o -> o.writeShort(id) }) }
    }

    /** Haritalar yüklensin: katılan hazır olduğunu bildirir, kuran herkesi (en çok 25 saniye) bekler. */
    private fun waitAll(dt: Float) {
        if (loading > 0 || !mapReady) return
        if (!selfLoaded) { selfLoaded = true; if (nm == 2) net.send(Net.pack(Net.LOADED)) }
        waitT += dt
        if (nm == 1 && (net.guests.all { it in loaded } || waitT > 25f)) { netWait = false; startMatch(difficulty) }
        if (nm == 2 && waitT > 60f) { net.leave(); net.error = "Maç başlamadı"; command(Input.TO_MENU) }
    }
}
