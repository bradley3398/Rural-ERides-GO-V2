package com.example.ui.screens

/**
 * Researched real-world factory visual DNA for all 88 PEV models in [AAA_PEV_MODELS]:
 * authentic manufacturer colorways, chassis blueprint classes, signature hardware variants,
 * wheelbase/tire proportions, and key structural features (hollow frames, windscreens,
 * dual-stem forks, double-wishbone arms, walnut wood tanks, RGB deck strips, roll cages, etc.).
 */
internal data class Pev3dRealWorldSpec(
  val blueprint: Pev3dBlueprintType,
  val variant: String,
  val bodyRgb: FloatArray,
  val secondaryRgb: FloatArray,
  val accentRgb: FloatArray,
  val caliperRgb: FloatArray,
  val frameRgb: FloatArray = floatArrayOf(0.16f, 0.18f, 0.21f),
  val seatRgb: FloatArray = floatArrayOf(0.13f, 0.13f, 0.15f),
  val rimRgb: FloatArray = floatArrayOf(0.16f, 0.17f, 0.20f),
  val wheelScale: Float = 1.0f,
  val tireWidthScale: Float = 1.0f,
  val bodyLengthScale: Float = 1.0f,
  val paintMetallic: Float = 0.56f,
  val hasWindscreen: Boolean = false,
  val hasDualHeadlights: Boolean = false,
  val hasRoundHeadlight: Boolean = false,
  val hasRgbDeckStrip: Boolean = false,
  val hasRollCage: Boolean = false,
  val hasRearRack: Boolean = false,
  val hasWoodTank: Boolean = false,
  val hasSolidDiscWheels: Boolean = false,
  val hasHollowFrame: Boolean = false,
)

internal object Pev3dRealWorldCatalog {
  private fun rgb(hex: Long): FloatArray = floatArrayOf(
    ((hex shr 16) and 0xFF) / 255f,
    ((hex shr 8) and 0xFF) / 255f,
    (hex and 0xFF) / 255f,
  )

  private val CARBON_BLK = rgb(0x1C1F26)
  private val MATTE_BLK = rgb(0x181B20)
  private val TITANIUM = rgb(0x474E59)
  private val RAW_ALU = rgb(0xB8C0CC)
  private val SILVER_MET = rgb(0xC8D0DA)
  private val PEARL_WHT = rgb(0xE6E9EE)
  private val STARK_RED = rgb(0xC81D25)
  private val CORSA_RED = rgb(0xB91C1C)
  private val KTM_ORANGE = rgb(0xF95700)
  private val INMOTION_ORG = rgb(0xEA580C)
  private val SURRON_YEL = rgb(0xEAB308)
  private val VSETT_YEL = rgb(0xFACC15)
  private val OHLINS_GOLD = rgb(0xD4AF37)
  private val KASHIMA_GOLD = rgb(0xC99A3B)
  private val FOREST_GRN = rgb(0x2D4F38)
  private val DESERT_TAN = rgb(0xA68A64)
  private val MOJAVE_SAND = rgb(0x9C835F)
  private val YETI_TURQ = rgb(0x00A8B5)
  private val MARINE_BLUE = rgb(0x1D4ED8)
  private val TEAL_CYAN = rgb(0x06B6D4)
  private val BMW_GREY = rgb(0x525B66)
  private val SADDLE_BRN = rgb(0x5C3A21)
  private val SADDLE_BLK = rgb(0x191B20)
  private val BRONZE_MET = rgb(0x8C6239)
  private val COPPER_ANO = rgb(0xC2592B)
  private val CHROME = rgb(0xDCE3EC)
  private val SAGE_ADV = rgb(0x4E5D52)
  private val BREMBO_RED = rgb(0xDC2626)
  private val BREMBO_GOLD = rgb(0xD4A438)

  fun specFor(name: String, category: String, voltage: Int): Pev3dRealWorldSpec {
    val n = name.lowercase()
    val c = category.lowercase()
    return when {
      // ==================== E-MOTOS & ELECTRIC DIRT BIKES ====================
      n.contains("ultra bee") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_MX_DIRT, variant = "SURRON_ULTRA_BEE",
        bodyRgb = CARBON_BLK, secondaryRgb = TITANIUM, accentRgb = SURRON_YEL, caliperRgb = BREMBO_GOLD,
        frameRgb = rgb(0x2A2E35), wheelScale = 1.03f, tireWidthScale = 1.05f, bodyLengthScale = 1.04f,
        paintMetallic = 0.48f,
      )
      n.contains("light bee") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_MX_DIRT, variant = "SURRON_LIGHT_BEE",
        bodyRgb = rgb(0x252A33), secondaryRgb = TITANIUM, accentRgb = OHLINS_GOLD, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 0.96f, tireWidthScale = 0.92f, bodyLengthScale = 0.96f,
        paintMetallic = 0.52f,
      )
      n.contains("storm bee") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_MX_DIRT, variant = "SURRON_STORM_BEE",
        bodyRgb = SURRON_YEL, secondaryRgb = CARBON_BLK, accentRgb = OHLINS_GOLD, caliperRgb = BREMBO_GOLD,
        frameRgb = RAW_ALU, wheelScale = 1.08f, tireWidthScale = 1.12f, bodyLengthScale = 1.08f,
        paintMetallic = 0.45f,
      )
      n.contains("talaria sting") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_MX_DIRT, variant = "TALARIA_STING",
        bodyRgb = MATTE_BLK, secondaryRgb = TITANIUM, accentRgb = CORSA_RED, caliperRgb = BREMBO_RED,
        frameRgb = rgb(0x23272F), wheelScale = 0.98f, tireWidthScale = 0.96f, bodyLengthScale = 0.98f,
        paintMetallic = 0.50f,
      )
      n.contains("talaria xxx") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_MX_DIRT, variant = "TALARIA_XXX",
        bodyRgb = MATTE_BLK, secondaryRgb = rgb(0x2B303A), accentRgb = CORSA_RED, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 0.92f, tireWidthScale = 1.04f, bodyLengthScale = 0.93f,
        paintMetallic = 0.44f,
      )
      n.contains("talaria komodo") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_MX_DIRT, variant = "TALARIA_KOMODO",
        bodyRgb = rgb(0x1E252B), secondaryRgb = TITANIUM, accentRgb = KTM_ORANGE, caliperRgb = BREMBO_GOLD,
        frameRgb = RAW_ALU, wheelScale = 1.05f, tireWidthScale = 1.08f, bodyLengthScale = 1.05f,
      )
      n.contains("stark varg") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_MX_DIRT, variant = "STARK_VARG_MX",
        bodyRgb = STARK_RED, secondaryRgb = CARBON_BLK, accentRgb = KASHIMA_GOLD, caliperRgb = BREMBO_RED,
        frameRgb = rgb(0x24272D), wheelScale = 1.10f, tireWidthScale = 1.14f, bodyLengthScale = 1.10f,
        paintMetallic = 0.62f,
      )
      n.contains("e-ride") || n.contains("eride") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_MX_DIRT, variant = "ERIDE_PRO_SS",
        bodyRgb = MATTE_BLK, secondaryRgb = TITANIUM, accentRgb = MARINE_BLUE, caliperRgb = BREMBO_GOLD,
        frameRgb = rgb(0x1F232A), wheelScale = 1.00f, tireWidthScale = 1.00f, bodyLengthScale = 1.00f,
      )
      n.contains("altis sigma") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_MX_DIRT, variant = "ALTIS_SIGMA",
        bodyRgb = CORSA_RED, secondaryRgb = CARBON_BLK, accentRgb = OHLINS_GOLD, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 1.04f, tireWidthScale = 1.06f, bodyLengthScale = 1.04f,
        paintMetallic = 0.68f,
      )
      n.contains("segway dirt") || n.contains("x260") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_MX_DIRT, variant = "SEGWAY_X260",
        bodyRgb = TITANIUM, secondaryRgb = MATTE_BLK, accentRgb = KTM_ORANGE, caliperRgb = BREMBO_RED,
        frameRgb = rgb(0x2B3038), wheelScale = 0.96f, tireWidthScale = 0.94f, bodyLengthScale = 0.96f,
      )
      n.contains("ktm freeride") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_MX_DIRT, variant = "KTM_FREERIDE",
        bodyRgb = KTM_ORANGE, secondaryRgb = PEARL_WHT, accentRgb = KTM_ORANGE, caliperRgb = BREMBO_GOLD,
        frameRgb = rgb(0x2A2D33), wheelScale = 1.07f, tireWidthScale = 1.06f, bodyLengthScale = 1.05f,
        paintMetallic = 0.42f,
      )
      n.contains("arctic leopard") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_MX_DIRT, variant = "ARCTIC_LEOPARD",
        bodyRgb = PEARL_WHT, secondaryRgb = CARBON_BLK, accentRgb = KTM_ORANGE, caliperRgb = BREMBO_RED,
        frameRgb = RAW_ALU, wheelScale = 1.06f, tireWidthScale = 1.08f, bodyLengthScale = 1.06f,
      )
      n.contains("rawrr mantis") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_MX_DIRT, variant = "RAWRR_MANTIS",
        bodyRgb = PEARL_WHT, secondaryRgb = MATTE_BLK, accentRgb = rgb(0x22C55E), caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 0.98f, tireWidthScale = 0.96f, bodyLengthScale = 0.98f,
      )
      n.contains("79bike") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_MX_DIRT, variant = "FALCON_79BIKE",
        bodyRgb = TITANIUM, secondaryRgb = CARBON_BLK, accentRgb = OHLINS_GOLD, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 0.98f, tireWidthScale = 0.98f, bodyLengthScale = 0.99f,
      )

      // ==================== STEALTH MONOCOQUE / UTILITY MOTOS ====================
      n.contains("stealth bomber") || n.contains("b-52") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_STEALTH_MONOCOQUE, variant = "STEALTH_B52",
        bodyRgb = CARBON_BLK, secondaryRgb = TITANIUM, accentRgb = CORSA_RED, caliperRgb = BREMBO_RED,
        frameRgb = rgb(0x20242C), wheelScale = 1.04f, tireWidthScale = 1.08f, bodyLengthScale = 1.04f,
        paintMetallic = 0.42f,
      )
      n.contains("cake kalk") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_STEALTH_MONOCOQUE, variant = "CAKE_KALK_SWEDISH",
        bodyRgb = PEARL_WHT, secondaryRgb = RAW_ALU, accentRgb = OHLINS_GOLD, caliperRgb = TITANIUM,
        frameRgb = RAW_ALU, seatRgb = MATTE_BLK, wheelScale = 1.00f, tireWidthScale = 0.92f, bodyLengthScale = 0.97f,
        paintMetallic = 0.30f, hasRoundHeadlight = true,
      )
      n.contains("volcon grunt") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_STEALTH_MONOCOQUE, variant = "VOLCON_GRUNT_BALLOON",
        bodyRgb = MOJAVE_SAND, secondaryRgb = MATTE_BLK, accentRgb = COPPER_ANO, caliperRgb = BREMBO_RED,
        frameRgb = rgb(0x22252A), wheelScale = 1.02f, tireWidthScale = 1.65f, bodyLengthScale = 1.02f,
        paintMetallic = 0.32f, hasRoundHeadlight = true,
      )

      // ==================== FUTURISTIC MAXI-SCOOTER ====================
      n.contains("bmw ce 04") || n.contains("ce 04") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_MAXI_SCOOTER, variant = "BMW_CE04",
        bodyRgb = BMW_GREY, secondaryRgb = PEARL_WHT, accentRgb = KTM_ORANGE, caliperRgb = TITANIUM,
        frameRgb = rgb(0x282E36), seatRgb = KTM_ORANGE, rimRgb = rgb(0x232830),
        wheelScale = 0.90f, tireWidthScale = 1.18f, bodyLengthScale = 1.12f, paintMetallic = 0.68f,
        hasWindscreen = true, hasSolidDiscWheels = true,
      )

      // ==================== ELECTRIC MOTORCYCLES & STREET TRACKERS ====================
      n.contains("sondors") || n.contains("metacycle") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_STREET_NAKED, variant = "SONDORS_HOLLOW",
        bodyRgb = SILVER_MET, secondaryRgb = CARBON_BLK, accentRgb = RAW_ALU, caliperRgb = TITANIUM,
        frameRgb = SILVER_MET, wheelScale = 0.98f, tireWidthScale = 1.08f, bodyLengthScale = 1.06f,
        paintMetallic = 0.80f, hasHollowFrame = true, hasRoundHeadlight = true,
      )
      n.contains("ryvid anthem") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_STREET_NAKED, variant = "RYVID_ANTHEM",
        bodyRgb = PEARL_WHT, secondaryRgb = RAW_ALU, accentRgb = SURRON_YEL, caliperRgb = BREMBO_GOLD,
        frameRgb = RAW_ALU, wheelScale = 0.97f, tireWidthScale = 1.05f, bodyLengthScale = 1.00f,
        paintMetallic = 0.60f,
      )
      n.contains("zero fxe") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_STREET_NAKED, variant = "ZERO_FXE_SUPERMOTO",
        bodyRgb = PEARL_WHT, secondaryRgb = CARBON_BLK, accentRgb = TEAL_CYAN, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 0.98f, tireWidthScale = 1.06f, bodyLengthScale = 1.01f,
        paintMetallic = 0.58f, hasRoundHeadlight = true,
      )
      n.contains("zero dsr") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_STREET_NAKED, variant = "ZERO_DSRX_ADV",
        bodyRgb = SAGE_ADV, secondaryRgb = CARBON_BLK, accentRgb = OHLINS_GOLD, caliperRgb = BREMBO_GOLD,
        frameRgb = rgb(0x282D34), wheelScale = 1.05f, tireWidthScale = 1.12f, bodyLengthScale = 1.08f,
        paintMetallic = 0.50f, hasWindscreen = true, hasRearRack = true,
      )
      n.contains("livewire") || n.contains("del mar") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_STREET_NAKED, variant = "LIVEWIRE_DEL_MAR",
        bodyRgb = PEARL_WHT, secondaryRgb = RAW_ALU, accentRgb = COPPER_ANO, caliperRgb = BREMBO_RED,
        frameRgb = RAW_ALU, wheelScale = 1.02f, tireWidthScale = 1.10f, bodyLengthScale = 1.04f,
        paintMetallic = 0.65f,
      )
      n.contains("energica experia") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_STREET_NAKED, variant = "ENERGICA_EXPERIA",
        bodyRgb = rgb(0x242830), secondaryRgb = STARK_RED, accentRgb = BREMBO_GOLD, caliperRgb = BREMBO_RED,
        frameRgb = TITANIUM, wheelScale = 1.04f, tireWidthScale = 1.15f, bodyLengthScale = 1.10f,
        paintMetallic = 0.72f, hasWindscreen = true, hasRearRack = true,
      )

      // ==================== SCRAMBLER & CAFE MOPED E-BIKES ====================
      n.contains("super73-rx") || n.contains("mojave") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_SCRAMBLER_MOPED, variant = "SUPER73_RX_MOJAVE",
        bodyRgb = MOJAVE_SAND, secondaryRgb = MATTE_BLK, accentRgb = OHLINS_GOLD, caliperRgb = BREMBO_RED,
        frameRgb = MOJAVE_SAND, seatRgb = SADDLE_BRN, wheelScale = 0.96f, tireWidthScale = 1.28f, bodyLengthScale = 0.98f,
        paintMetallic = 0.36f, hasRoundHeadlight = true,
      )
      n.contains("super73-s2") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_SCRAMBLER_MOPED, variant = "SUPER73_S2",
        bodyRgb = MARINE_BLUE, secondaryRgb = MATTE_BLK, accentRgb = RAW_ALU, caliperRgb = TITANIUM,
        frameRgb = rgb(0x162A4C), seatRgb = SADDLE_BRN, wheelScale = 0.96f, tireWidthScale = 1.26f, bodyLengthScale = 0.98f,
        paintMetallic = 0.56f, hasRoundHeadlight = true,
      )
      n.contains("onyx rcr") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_SCRAMBLER_MOPED, variant = "ONYX_RCR_CAFE",
        bodyRgb = TITANIUM, secondaryRgb = SADDLE_BRN, accentRgb = OHLINS_GOLD, caliperRgb = BREMBO_RED,
        frameRgb = rgb(0x272B33), seatRgb = SADDLE_BRN, wheelScale = 0.98f, tireWidthScale = 1.16f, bodyLengthScale = 1.02f,
        paintMetallic = 0.52f, hasRoundHeadlight = true, hasWoodTank = true,
      )
      n.contains("juiced hyperscrambler") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_SCRAMBLER_MOPED, variant = "JUICED_DUAL_BATT",
        bodyRgb = SILVER_MET, secondaryRgb = MATTE_BLK, accentRgb = CORSA_RED, caliperRgb = BREMBO_RED,
        frameRgb = SILVER_MET, seatRgb = SADDLE_BLK, wheelScale = 0.96f, tireWidthScale = 1.25f, bodyLengthScale = 1.00f,
        hasRoundHeadlight = true,
      )
      n.contains("ariel rider grizzly") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_SCRAMBLER_MOPED, variant = "GRIZZLY_DUAL_MOTOR",
        bodyRgb = CORSA_RED, secondaryRgb = MATTE_BLK, accentRgb = OHLINS_GOLD, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, seatRgb = SADDLE_BLK, wheelScale = 0.97f, tireWidthScale = 1.28f, bodyLengthScale = 1.01f,
        hasRoundHeadlight = true,
      )
      n.contains("revv 1") || n.contains("ride1up") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_SCRAMBLER_MOPED, variant = "REVV1_DRT",
        bodyRgb = FOREST_GRN, secondaryRgb = MATTE_BLK, accentRgb = OHLINS_GOLD, caliperRgb = BREMBO_RED,
        frameRgb = FOREST_GRN, seatRgb = SADDLE_BRN, wheelScale = 0.97f, tireWidthScale = 1.26f, bodyLengthScale = 1.00f,
        hasRoundHeadlight = true,
      )
      n.contains("monday") || n.contains("anza") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_SCRAMBLER_MOPED, variant = "MONDAY_ANZA",
        bodyRgb = BRONZE_MET, secondaryRgb = MATTE_BLK, accentRgb = OHLINS_GOLD, caliperRgb = TITANIUM,
        frameRgb = MATTE_BLK, seatRgb = SADDLE_BRN, wheelScale = 0.96f, tireWidthScale = 1.22f, bodyLengthScale = 0.99f,
        hasRoundHeadlight = true,
      )
      n.contains("billy goat") || n.contains("goat power") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_SCRAMBLER_MOPED, variant = "BILLY_GOAT_72V",
        bodyRgb = STARK_RED, secondaryRgb = CARBON_BLK, accentRgb = OHLINS_GOLD, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, seatRgb = SADDLE_BLK, wheelScale = 0.98f, tireWidthScale = 1.28f, bodyLengthScale = 1.02f,
        hasRoundHeadlight = true,
      )
      n.contains("zooz") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_SCRAMBLER_MOPED, variant = "ZOOZ_BMX_CHROME",
        bodyRgb = CHROME, secondaryRgb = MATTE_BLK, accentRgb = CHROME, caliperRgb = TITANIUM,
        frameRgb = CHROME, seatRgb = SADDLE_BLK, wheelScale = 1.02f, tireWidthScale = 0.92f, bodyLengthScale = 0.96f,
        paintMetallic = 0.92f, hasRoundHeadlight = true,
      )

      // ==================== 26x4 ALL-TERRAIN FAT E-BIKE ====================
      n.contains("aventon aventure") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_FAT_ALLTERRAIN, variant = "AVENTON_AVENTURE2",
        bodyRgb = FOREST_GRN, secondaryRgb = MATTE_BLK, accentRgb = RAW_ALU, caliperRgb = TITANIUM,
        frameRgb = FOREST_GRN, seatRgb = SADDLE_BLK, wheelScale = 1.08f, tireWidthScale = 1.32f, bodyLengthScale = 1.04f,
        paintMetallic = 0.48f, hasRearRack = true,
      )

      // ==================== CARBON FULL-SUSPENSION ENDURO E-MTBS ====================
      n.contains("turbo levo") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_MOUNTAIN_FULLSUSP, variant = "SPECIALIZED_LEVO",
        bodyRgb = CARBON_BLK, secondaryRgb = TITANIUM, accentRgb = KASHIMA_GOLD, caliperRgb = TITANIUM,
        frameRgb = CARBON_BLK, wheelScale = 1.06f, tireWidthScale = 0.88f, bodyLengthScale = 1.03f,
        paintMetallic = 0.40f,
      )
      n.contains("santa cruz") || n.contains("bullit") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_MOUNTAIN_FULLSUSP, variant = "SANTACRUZ_BULLIT",
        bodyRgb = COPPER_ANO, secondaryRgb = CARBON_BLK, accentRgb = KASHIMA_GOLD, caliperRgb = TITANIUM,
        frameRgb = COPPER_ANO, wheelScale = 1.06f, tireWidthScale = 0.90f, bodyLengthScale = 1.04f,
        paintMetallic = 0.62f,
      )
      n.contains("trek rail") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_MOUNTAIN_FULLSUSP, variant = "TREK_RAIL_99",
        bodyRgb = CORSA_RED, secondaryRgb = CARBON_BLK, accentRgb = KASHIMA_GOLD, caliperRgb = BREMBO_RED,
        frameRgb = rgb(0x22161A), wheelScale = 1.06f, tireWidthScale = 0.88f, bodyLengthScale = 1.03f,
        paintMetallic = 0.60f,
      )
      n.contains("yeti 160e") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_MOUNTAIN_FULLSUSP, variant = "YETI_160E_TURQ",
        bodyRgb = YETI_TURQ, secondaryRgb = CARBON_BLK, accentRgb = KASHIMA_GOLD, caliperRgb = TITANIUM,
        frameRgb = YETI_TURQ, wheelScale = 1.06f, tireWidthScale = 0.90f, bodyLengthScale = 1.04f,
        paintMetallic = 0.46f,
      )

      // ==================== COMPACT FOLDING & CARGO UTILITY E-BIKES ====================
      n.contains("lectric xp") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_COMPACT_FOLDING, variant = "LECTRIC_XP3",
        bodyRgb = PEARL_WHT, secondaryRgb = MATTE_BLK, accentRgb = TEAL_CYAN, caliperRgb = TITANIUM,
        frameRgb = PEARL_WHT, wheelScale = 0.94f, tireWidthScale = 1.15f, bodyLengthScale = 0.92f,
        paintMetallic = 0.42f, hasRearRack = true,
      )
      n.contains("radrunner") || n.contains("rad power") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_COMPACT_FOLDING, variant = "RADRUNNER_3PLUS",
        bodyRgb = TITANIUM, secondaryRgb = MATTE_BLK, accentRgb = KTM_ORANGE, caliperRgb = TITANIUM,
        frameRgb = TITANIUM, seatRgb = SADDLE_BRN, wheelScale = 0.94f, tireWidthScale = 1.18f, bodyLengthScale = 0.95f,
        hasRearRack = true, hasRoundHeadlight = true,
      )
      n.contains("tern gsd") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_COMPACT_FOLDING, variant = "TERN_GSD_LONGTAIL",
        bodyRgb = FOREST_GRN, secondaryRgb = MATTE_BLK, accentRgb = RAW_ALU, caliperRgb = TITANIUM,
        frameRgb = FOREST_GRN, wheelScale = 0.90f, tireWidthScale = 1.05f, bodyLengthScale = 1.10f,
        hasRearRack = true,
      )

      // ==================== DUAL-STEM OFF-ROAD HYPERSCOOTERS ====================
      n.contains("wolf king gtr") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_DUAL_STEM_OFFROAD, variant = "KAABO_WOLF_GTR",
        bodyRgb = MATTE_BLK, secondaryRgb = OHLINS_GOLD, accentRgb = OHLINS_GOLD, caliperRgb = BREMBO_RED,
        frameRgb = OHLINS_GOLD, wheelScale = 1.08f, tireWidthScale = 1.24f, bodyLengthScale = 1.05f,
        paintMetallic = 0.72f, hasDualHeadlights = true,
      )
      n.contains("wolf king") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_DUAL_STEM_OFFROAD, variant = "KAABO_WOLF_PRO",
        bodyRgb = MATTE_BLK, secondaryRgb = OHLINS_GOLD, accentRgb = OHLINS_GOLD, caliperRgb = BREMBO_RED,
        frameRgb = OHLINS_GOLD, wheelScale = 1.04f, tireWidthScale = 1.18f, bodyLengthScale = 1.04f,
        paintMetallic = 0.68f, hasDualHeadlights = true,
      )
      n.contains("wolf warrior") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_DUAL_STEM_OFFROAD, variant = "KAABO_WARRIOR_X",
        bodyRgb = MATTE_BLK, secondaryRgb = CORSA_RED, accentRgb = OHLINS_GOLD, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 0.98f, tireWidthScale = 1.14f, bodyLengthScale = 0.96f,
        hasDualHeadlights = true,
      )
      n.contains("dualtron x limited") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_DUAL_STEM_OFFROAD, variant = "DUALTRON_X_TITAN",
        bodyRgb = CARBON_BLK, secondaryRgb = TITANIUM, accentRgb = CORSA_RED, caliperRgb = BREMBO_RED,
        frameRgb = rgb(0x1E2128), wheelScale = 1.16f, tireWidthScale = 1.38f, bodyLengthScale = 1.12f,
        hasDualHeadlights = true, hasRgbDeckStrip = true,
      )
      n.contains("dualtron storm") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_DUAL_STEM_OFFROAD, variant = "DUALTRON_STORM",
        bodyRgb = CARBON_BLK, secondaryRgb = TITANIUM, accentRgb = CORSA_RED, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 1.04f, tireWidthScale = 1.16f, bodyLengthScale = 1.05f,
        hasRgbDeckStrip = true,
      )
      n.contains("dualtron thunder") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_DUAL_STEM_OFFROAD, variant = "DUALTRON_THUNDER3",
        bodyRgb = MATTE_BLK, secondaryRgb = TITANIUM, accentRgb = CORSA_RED, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 1.04f, tireWidthScale = 1.18f, bodyLengthScale = 1.03f,
        hasRgbDeckStrip = true,
      )
      n.contains("dualtron victor") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_DUAL_STEM_OFFROAD, variant = "DUALTRON_VICTOR",
        bodyRgb = MATTE_BLK, secondaryRgb = TITANIUM, accentRgb = CORSA_RED, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 0.96f, tireWidthScale = 1.06f, bodyLengthScale = 0.96f,
        hasRgbDeckStrip = true,
      )
      n.contains("zero 11x") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_DUAL_STEM_OFFROAD, variant = "ZERO_11X",
        bodyRgb = MATTE_BLK, secondaryRgb = CORSA_RED, accentRgb = CORSA_RED, caliperRgb = BREMBO_RED,
        frameRgb = CORSA_RED, wheelScale = 1.04f, tireWidthScale = 1.16f, bodyLengthScale = 1.04f,
        hasDualHeadlights = true,
      )

      // ==================== TUBULAR / BILLET / STREET-RACER HYPERSCOOTERS ====================
      n.contains("nami burn-e") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_TUBULAR_RACING, variant = "NAMI_BURNE_TUBULAR",
        bodyRgb = MATTE_BLK, secondaryRgb = CARBON_BLK, accentRgb = CORSA_RED, caliperRgb = BREMBO_RED,
        frameRgb = rgb(0x20232A), wheelScale = 1.06f, tireWidthScale = 1.20f, bodyLengthScale = 1.07f,
        hasRoundHeadlight = true,
      )
      n.contains("nami klima") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_TUBULAR_RACING, variant = "NAMI_KLIMA",
        bodyRgb = MATTE_BLK, secondaryRgb = CARBON_BLK, accentRgb = KTM_ORANGE, caliperRgb = BREMBO_RED,
        frameRgb = rgb(0x22262E), wheelScale = 0.98f, tireWidthScale = 1.08f, bodyLengthScale = 0.96f,
        hasRoundHeadlight = true,
      )
      n.contains("rion apex") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_TUBULAR_RACING, variant = "RION_CARBON_TRACK",
        bodyRgb = CARBON_BLK, secondaryRgb = CARBON_BLK, accentRgb = CORSA_RED, caliperRgb = BREMBO_RED,
        frameRgb = CARBON_BLK, wheelScale = 1.02f, tireWidthScale = 1.28f, bodyLengthScale = 1.06f,
        paintMetallic = 0.42f,
      )
      n.contains("teverun fighter") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_TUBULAR_RACING, variant = "TEVERUN_7260R_RGB",
        bodyRgb = CARBON_BLK, secondaryRgb = TITANIUM, accentRgb = TEAL_CYAN, caliperRgb = BREMBO_RED,
        frameRgb = rgb(0x1E222B), wheelScale = 1.14f, tireWidthScale = 1.28f, bodyLengthScale = 1.10f,
        hasRgbDeckStrip = true, hasDualHeadlights = true,
      )
      n.contains("vsett 10") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_TUBULAR_RACING, variant = "VSETT_10_APEX",
        bodyRgb = VSETT_YEL, secondaryRgb = MATTE_BLK, accentRgb = VSETT_YEL, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 1.00f, tireWidthScale = 1.10f, bodyLengthScale = 1.00f,
      )
      n.contains("mantis king") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_TUBULAR_RACING, variant = "KAABO_MANTIS_KING",
        bodyRgb = MATTE_BLK, secondaryRgb = OHLINS_GOLD, accentRgb = OHLINS_GOLD, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 0.98f, tireWidthScale = 1.08f, bodyLengthScale = 0.98f,
        hasRgbDeckStrip = true,
      )
      n.contains("weped") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_TUBULAR_RACING, variant = "WEPED_CNC_BILLET",
        bodyRgb = RAW_ALU, secondaryRgb = MATTE_BLK, accentRgb = CORSA_RED, caliperRgb = BREMBO_RED,
        frameRgb = RAW_ALU, wheelScale = 1.04f, tireWidthScale = 1.32f, bodyLengthScale = 1.06f,
        paintMetallic = 0.90f, hasDualHeadlights = true, hasRgbDeckStrip = true,
      )
      n.contains("slack core") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_TUBULAR_RACING, variant = "SLACK_CORE_TRACK",
        bodyRgb = TITANIUM, secondaryRgb = RAW_ALU, accentRgb = TEAL_CYAN, caliperRgb = BREMBO_RED,
        frameRgb = RAW_ALU, wheelScale = 1.05f, tireWidthScale = 1.30f, bodyLengthScale = 1.08f,
        paintMetallic = 0.85f,
      )
      n.contains("mukuta") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_TUBULAR_RACING, variant = "MUKUTA_QUAD",
        bodyRgb = rgb(0x282C34), secondaryRgb = COPPER_ANO, accentRgb = COPPER_ANO, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 1.00f, tireWidthScale = 1.10f, bodyLengthScale = 1.00f,
        hasDualHeadlights = true,
      )

      // ==================== MONOCOQUE AERO & COMMUTER SCOOTERS ====================
      n.contains("segway") && n.contains("gt2") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_MONOCOQUE_AERO, variant = "SEGWAY_GT2_WISHBONE",
        bodyRgb = TITANIUM, secondaryRgb = MATTE_BLK, accentRgb = KTM_ORANGE, caliperRgb = BREMBO_RED,
        frameRgb = rgb(0x262B34), wheelScale = 1.04f, tireWidthScale = 1.18f, bodyLengthScale = 1.08f,
        paintMetallic = 0.68f, hasRgbDeckStrip = true,
      )
      n.contains("segway") && n.contains("gt1") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_MONOCOQUE_AERO, variant = "SEGWAY_GT1_WISHBONE",
        bodyRgb = SILVER_MET, secondaryRgb = MATTE_BLK, accentRgb = CORSA_RED, caliperRgb = BREMBO_RED,
        frameRgb = rgb(0x2A303A), wheelScale = 1.03f, tireWidthScale = 1.16f, bodyLengthScale = 1.07f,
        paintMetallic = 0.66f,
      )
      n.contains("inmotion rs") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_MONOCOQUE_AERO, variant = "INMOTION_RS_ARCH",
        bodyRgb = MATTE_BLK, secondaryRgb = VSETT_YEL, accentRgb = VSETT_YEL, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 1.05f, tireWidthScale = 1.18f, bodyLengthScale = 1.07f,
        hasRgbDeckStrip = true,
      )
      n.contains("apollo pro") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_MONOCOQUE_AERO, variant = "APOLLO_PRO_UNIBODY",
        bodyRgb = TITANIUM, secondaryRgb = MATTE_BLK, accentRgb = KTM_ORANGE, caliperRgb = TITANIUM,
        frameRgb = TITANIUM, wheelScale = 1.00f, tireWidthScale = 1.10f, bodyLengthScale = 1.02f,
        paintMetallic = 0.72f, hasRgbDeckStrip = true,
      )
      n.contains("p100s") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_MONOCOQUE_AERO, variant = "SEGWAY_P100S",
        bodyRgb = MATTE_BLK, secondaryRgb = TITANIUM, accentRgb = KTM_ORANGE, caliperRgb = TITANIUM,
        frameRgb = MATTE_BLK, wheelScale = 0.94f, tireWidthScale = 1.00f, bodyLengthScale = 0.96f,
      )
      n.contains("emove cruiser") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_MONOCOQUE_AERO, variant = "EMOVE_CRUISER",
        bodyRgb = MATTE_BLK, secondaryRgb = TITANIUM, accentRgb = KTM_ORANGE, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 0.94f, tireWidthScale = 1.02f, bodyLengthScale = 1.00f,
      )
      n.contains("inmotion climber") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_MONOCOQUE_AERO, variant = "INMOTION_CLIMBER",
        bodyRgb = rgb(0x28303D), secondaryRgb = MATTE_BLK, accentRgb = TEAL_CYAN, caliperRgb = TITANIUM,
        frameRgb = rgb(0x232833), wheelScale = 0.88f, tireWidthScale = 0.92f, bodyLengthScale = 0.90f,
      )
      n.contains("niu kqi") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_MONOCOQUE_AERO, variant = "NIU_KQI_HALO",
        bodyRgb = TITANIUM, secondaryRgb = MATTE_BLK, accentRgb = CORSA_RED, caliperRgb = TITANIUM,
        frameRgb = TITANIUM, wheelScale = 0.92f, tireWidthScale = 0.96f, bodyLengthScale = 0.94f,
        hasRoundHeadlight = true,
      )

      // ==================== ARMORED ROLL-CAGE EUCS (VETERAN / LEAPERKIM) ====================
      n.contains("sherman-s") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EUC_ARMORED_ROLLCAGE, variant = "VETERAN_SHERMAN_S",
        bodyRgb = RAW_ALU, secondaryRgb = MATTE_BLK, accentRgb = RAW_ALU, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 1.06f, tireWidthScale = 1.10f,
        paintMetallic = 0.78f, hasRollCage = true, hasRoundHeadlight = true,
      )
      n.contains("sherman-l") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EUC_ARMORED_ROLLCAGE, variant = "VETERAN_SHERMAN_L",
        bodyRgb = TITANIUM, secondaryRgb = MATTE_BLK, accentRgb = OHLINS_GOLD, caliperRgb = BREMBO_GOLD,
        frameRgb = MATTE_BLK, wheelScale = 1.08f, tireWidthScale = 1.12f,
        paintMetallic = 0.72f, hasRollCage = true, hasRoundHeadlight = true,
      )
      n.contains("patton") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EUC_ARMORED_ROLLCAGE, variant = "LEAPERKIM_PATTON",
        bodyRgb = MATTE_BLK, secondaryRgb = TITANIUM, accentRgb = CORSA_RED, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 0.94f, tireWidthScale = 1.14f,
        paintMetallic = 0.45f, hasRollCage = true, hasRoundHeadlight = true,
      )
      n.contains("lynx") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EUC_ARMORED_ROLLCAGE, variant = "LEAPERKIM_LYNX",
        bodyRgb = rgb(0x232730), secondaryRgb = MATTE_BLK, accentRgb = STARK_RED, caliperRgb = BREMBO_RED,
        frameRgb = rgb(0x282D36), wheelScale = 1.04f, tireWidthScale = 1.08f,
        paintMetallic = 0.58f, hasRollCage = true,
      )
      n.contains("oryx") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EUC_ARMORED_ROLLCAGE, variant = "LEAPERKIM_ORYX",
        bodyRgb = TITANIUM, secondaryRgb = CARBON_BLK, accentRgb = OHLINS_GOLD, caliperRgb = BREMBO_GOLD,
        frameRgb = MATTE_BLK, wheelScale = 1.10f, tireWidthScale = 1.16f,
        paintMetallic = 0.65f, hasRollCage = true, hasDualHeadlights = true,
      )

      // ==================== SLIM TOWER / QUAD-STANCHION EUCS ====================
      n.contains("v13") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EUC_SLIM_TOWER_SUSP, variant = "INMOTION_V13_TOWER",
        bodyRgb = MATTE_BLK, secondaryRgb = TITANIUM, accentRgb = TEAL_CYAN, caliperRgb = TEAL_CYAN,
        frameRgb = TITANIUM, wheelScale = 1.12f, tireWidthScale = 1.02f,
        paintMetallic = 0.56f, hasRollCage = true,
      )
      n.contains("v14") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EUC_SLIM_TOWER_SUSP, variant = "INMOTION_V14_ADV",
        bodyRgb = rgb(0x272B32), secondaryRgb = MATTE_BLK, accentRgb = INMOTION_ORG, caliperRgb = INMOTION_ORG,
        frameRgb = INMOTION_ORG, wheelScale = 0.94f, tireWidthScale = 1.16f,
        paintMetallic = 0.48f,
      )
      n.contains("v11y") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EUC_SLIM_TOWER_SUSP, variant = "INMOTION_V11Y",
        bodyRgb = MATTE_BLK, secondaryRgb = TITANIUM, accentRgb = TEAL_CYAN, caliperRgb = TEAL_CYAN,
        frameRgb = MATTE_BLK, wheelScale = 0.98f, tireWidthScale = 0.96f,
      )
      n.contains("f22") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EUC_SLIM_TOWER_SUSP, variant = "KINGSONG_F22_QUAD",
        bodyRgb = rgb(0x252A34), secondaryRgb = MATTE_BLK, accentRgb = SURRON_YEL, caliperRgb = BREMBO_GOLD,
        frameRgb = TITANIUM, wheelScale = 1.06f, tireWidthScale = 1.12f,
        hasRgbDeckStrip = true,
      )
      n.contains("nosfet") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EUC_SLIM_TOWER_SUSP, variant = "NOSFET_APEX_CNC",
        bodyRgb = TITANIUM, secondaryRgb = RAW_ALU, accentRgb = STARK_RED, caliperRgb = BREMBO_RED,
        frameRgb = RAW_ALU, wheelScale = 1.02f, tireWidthScale = 1.06f,
        paintMetallic = 0.76f,
      )

      // ==================== OPEN-SKELETON & LINKAGE TRAIL EUCS ====================
      n.contains("s22") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EUC_AERO_TRAIL, variant = "KINGSONG_S22_SKELETON",
        bodyRgb = MATTE_BLK, secondaryRgb = CARBON_BLK, accentRgb = VSETT_YEL, caliperRgb = BREMBO_GOLD,
        frameRgb = MATTE_BLK, wheelScale = 1.04f, tireWidthScale = 1.08f,
      )
      n.contains("s19") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EUC_AERO_TRAIL, variant = "KINGSONG_S19",
        bodyRgb = MATTE_BLK, secondaryRgb = TITANIUM, accentRgb = KTM_ORANGE, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 0.98f, tireWidthScale = 1.02f, hasRgbDeckStrip = true,
      )
      n.contains("begode master pro") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EUC_AERO_TRAIL, variant = "BEGODE_MASTER_PRO",
        bodyRgb = MATTE_BLK, secondaryRgb = CARBON_BLK, accentRgb = STARK_RED, caliperRgb = BREMBO_RED,
        frameRgb = rgb(0x242830), wheelScale = 1.12f, tireWidthScale = 1.14f,
      )
      n.contains("begode panther") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EUC_AERO_TRAIL, variant = "BEGODE_PANTHER",
        bodyRgb = CARBON_BLK, secondaryRgb = TITANIUM, accentRgb = STARK_RED, caliperRgb = BREMBO_RED,
        frameRgb = CARBON_BLK, wheelScale = 1.12f, tireWidthScale = 1.12f,
      )
      n.contains("begode extreme") || n.contains("begode t4") || n.contains("begode blitz") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EUC_AERO_TRAIL, variant = "BEGODE_EXTREME_LINKAGE",
        bodyRgb = MATTE_BLK, secondaryRgb = TITANIUM, accentRgb = STARK_RED, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 0.94f, tireWidthScale = 1.14f,
      )
      n.contains("begode") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EUC_AERO_TRAIL, variant = "BEGODE_MASTER",
        bodyRgb = MATTE_BLK, secondaryRgb = CARBON_BLK, accentRgb = CORSA_RED, caliperRgb = BREMBO_RED,
        frameRgb = MATTE_BLK, wheelScale = 1.04f, tireWidthScale = 1.06f,
      )

      // ==================== CARBON ELECTRIC HYDROFOILS ====================
      n.contains("fliteboard") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.HYDROFOIL_EFOIL, variant = "FLITEBOARD_ULTRA",
        bodyRgb = rgb(0x1B3B6F), secondaryRgb = CARBON_BLK, accentRgb = SILVER_MET, caliperRgb = TEAL_CYAN,
        frameRgb = CARBON_BLK, bodyLengthScale = 0.96f, paintMetallic = 0.72f,
      )
      n.contains("lift4") || n.contains("lift ") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.HYDROFOIL_EFOIL, variant = "LIFT4_CARBON",
        bodyRgb = CARBON_BLK, secondaryRgb = CARBON_BLK, accentRgb = TEAL_CYAN, caliperRgb = RAW_ALU,
        frameRgb = CARBON_BLK, bodyLengthScale = 1.04f, paintMetallic = 0.50f,
      )
      n.contains("waydoo") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.HYDROFOIL_EFOIL, variant = "WAYDOO_EVO",
        bodyRgb = KTM_ORANGE, secondaryRgb = TITANIUM, accentRgb = RAW_ALU, caliperRgb = KTM_ORANGE,
        frameRgb = TITANIUM, bodyLengthScale = 1.00f, paintMetallic = 0.45f,
      )

      // ==================== GENERIC REAL-WORLD FALLBACKS ====================
      c.contains("hydrofoil") || c.contains("efoil") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.HYDROFOIL_EFOIL, variant = "FLITEBOARD_ULTRA",
        bodyRgb = MARINE_BLUE, secondaryRgb = CARBON_BLK, accentRgb = SILVER_MET, caliperRgb = TEAL_CYAN,
      )
      c.contains("unicycle") || c.contains("euc") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EUC_AERO_TRAIL, variant = "BEGODE_MASTER",
        bodyRgb = MATTE_BLK, secondaryRgb = TITANIUM, accentRgb = CORSA_RED, caliperRgb = BREMBO_RED,
      )
      c.contains("scooter") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.SCOOTER_TUBULAR_RACING, variant = "NAMI_BURNE_TUBULAR",
        bodyRgb = MATTE_BLK, secondaryRgb = TITANIUM, accentRgb = CORSA_RED, caliperRgb = BREMBO_RED,
      )
      c.contains("mountain") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_MOUNTAIN_FULLSUSP, variant = "SPECIALIZED_LEVO",
        bodyRgb = CARBON_BLK, secondaryRgb = TITANIUM, accentRgb = KASHIMA_GOLD, caliperRgb = TITANIUM,
      )
      c.contains("folding") || c.contains("utility") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_COMPACT_FOLDING, variant = "LECTRIC_XP3",
        bodyRgb = PEARL_WHT, secondaryRgb = MATTE_BLK, accentRgb = TEAL_CYAN, caliperRgb = TITANIUM,
        hasRearRack = true,
      )
      c.contains("e-bike") || c.contains("ebike") || c.contains("scrambler") || c.contains("moped") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EBIKE_SCRAMBLER_MOPED, variant = "SUPER73_RX_MOJAVE",
        bodyRgb = MOJAVE_SAND, secondaryRgb = MATTE_BLK, accentRgb = OHLINS_GOLD, caliperRgb = BREMBO_RED,
        hasRoundHeadlight = true,
      )
      c.contains("motorcycle") -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_STREET_NAKED, variant = "ZERO_FXE_SUPERMOTO",
        bodyRgb = PEARL_WHT, secondaryRgb = CARBON_BLK, accentRgb = TEAL_CYAN, caliperRgb = BREMBO_RED,
      )
      else -> Pev3dRealWorldSpec(
        blueprint = Pev3dBlueprintType.EMOTO_MX_DIRT, variant = "SURRON_LIGHT_BEE",
        bodyRgb = if (voltage >= 100) CARBON_BLK else TITANIUM,
        secondaryRgb = TITANIUM, accentRgb = OHLINS_GOLD, caliperRgb = BREMBO_RED,
      )
    }
  }
}
