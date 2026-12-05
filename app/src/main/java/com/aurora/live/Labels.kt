package com.aurora.live

data class LabelDef(val key: String, val emoji: String, val name: String, val alert: Boolean)

/** key = exact YAMNet class name. 90 sound labels. */
object Labels {
    private val alerts = setOf("Alarm", "Alarm clock", "Smoke detector, smoke alarm", "Fire alarm", "Siren",
        "Emergency vehicle", "Doorbell", "Baby cry, infant cry", "Glass", "Shatter", "Gunshot, gunfire",
        "Explosion", "Screaming", "Vehicle horn, car horn, honking", "Buzzer")
    private const val RAW = """Music|🎵|Music
Singing|🎤|Singing
Whistling|😗|Whistling
Whistle|📯|Whistle
Alarm|⏰|Alarm
Alarm clock|⏰|Alarm clock
Smoke detector, smoke alarm|🚨|Smoke alarm
Fire alarm|🔥|Fire alarm
Siren|🚨|Siren
Emergency vehicle|🚑|Emergency vehicle
Buzzer|🔔|Buzzer
Beep, bleep|📟|Beep
Doorbell|🔔|Doorbell
Knock|🚪|Knock
Door|🚪|Door
Slam|💥|Slam
Telephone|☎️|Telephone
Telephone bell ringing|📞|Phone ringing
Ringtone|📱|Ringtone
Speech|🗣️|Speech
Laughter|😂|Laughter
Crying, sobbing|😢|Crying
Baby cry, infant cry|👶|Baby crying
Whimper|🥺|Whimper
Cough|🤧|Cough
Sneeze|🤧|Sneeze
Hiccup|😮|Hiccup
Burping, eructation|🫢|Burp
Snoring|😴|Snoring
Clapping|👏|Clapping
Applause|👏|Applause
Cheering|📣|Cheering
Screaming|😱|Screaming
Shout|📢|Shout
Yell|🗯️|Yell
Footsteps|👣|Footsteps
Heartbeat|❤️|Heartbeat
Breathing|🌬️|Breathing
Crowd|👥|Crowd
Children playing|🧒|Children playing
Dog|🐶|Dog
Bark|🐕|Barking
Cat|🐱|Cat
Meow|🐈|Meow
Bird|🐦|Bird
Rooster|🐓|Rooster
Vehicle horn, car horn, honking|🚗|Car horn
Car|🚗|Car
Truck|🚚|Truck
Bus|🚌|Bus
Motorcycle|🏍️|Motorcycle
Train|🚆|Train
Aircraft|✈️|Aircraft
Helicopter|🚁|Helicopter
Bicycle bell|🚲|Bicycle bell
Thunder|⛈️|Thunder
Rain|🌧️|Rain
Wind|💨|Wind
Water|💧|Water
Fire|🔥|Fire
Crackle|✨|Crackle
Toilet flush|🚽|Toilet flush
Sink (filling or washing)|🚰|Sink
Typing|⌨️|Typing
Computer keyboard|⌨️|Keyboard
Microwave oven|🍲|Microwave
Vacuum cleaner|🧹|Vacuum
Blender|🥤|Blender
Frying (food)|🍳|Frying
Boiling|♨️|Boiling
Cutlery, silverware|🍴|Cutlery
Zipper|🤐|Zipper
Hammer|🔨|Hammer
Drill|🛠️|Drill
Chainsaw|🪚|Chainsaw
Gunshot, gunfire|🔫|Gunshot
Explosion|💣|Explosion
Glass|🥂|Glass
Shatter|💔|Shatter
Guitar|🎸|Guitar
Piano|🎹|Piano
Drum|🥁|Drum
Violin, fiddle|🎻|Violin
Bell|🔔|Bell
Wind chime|🎐|Wind chime
Camera|📷|Camera
Tick|⏱️|Ticking
Clock|🕒|Clock
Dishes, pots, and pans|🍽️|Dishes
Clicking|🖱️|Clicking
Printer|🖨️|Printer
Sewing machine|🧵|Sewing machine
Power tool|🔧|Power tool
Engine|⚙️|Engine
Motor vehicle (road)|🛣️|Road traffic"""
    val all: List<LabelDef> = RAW.lines().map { l ->
        val (k, e, n) = l.split("|"); LabelDef(k, e, n, k in alerts)
    }
    val byKey: Map<String, LabelDef> = all.associateBy { it.key }
}
