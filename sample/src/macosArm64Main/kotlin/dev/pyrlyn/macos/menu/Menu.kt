package dev.pyrlyn.macos.menu

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun localItemRoundTrip(): Boolean = memScoped {
    // libmenu may retain the string pointers until the item is freed.
    val name = "fixture".cstr
    val description = "local item".cstr
    val item = new_item(name.ptr, description.ptr) ?: return@memScoped false
    try {
        item_name(item)?.toKString() == "fixture" && item_description(item)?.toKString() == "local item"
    } finally {
        check(free_item(item) == 0) { "Unable to free local menu item" }
    }
}
