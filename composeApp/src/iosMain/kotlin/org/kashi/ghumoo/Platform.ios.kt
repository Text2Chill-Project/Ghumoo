package org.kashi.ghumoo

import platform.UIKit.UIDevice
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSUUID
import platform.Foundation.timeIntervalSince1970

class IOSPlatform: Platform {
    override val name: String = UIDevice.currentDevice.systemName() + " " + UIDevice.currentDevice.systemVersion
}

actual fun getPlatform(): Platform = IOSPlatform()
actual fun getCurrentTimestamp(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()
actual fun getFormattedDate(): String {
    val formatter = NSDateFormatter()
    formatter.dateFormat = "MMM d, yyyy"
    return formatter.stringFromDate(NSDate())
}
actual fun generateUuid(): String = NSUUID().UUIDString()
