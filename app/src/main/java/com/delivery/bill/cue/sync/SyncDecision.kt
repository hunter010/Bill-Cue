package com.delivery.bill.cue.sync

enum class SyncDecision { UPLOAD, DOWNLOAD, UNCHANGED, CONFLICT }
fun syncDecision(local:String,remote:String?,base:String?):SyncDecision=when {
    remote==null->SyncDecision.UPLOAD
    local==remote->SyncDecision.UNCHANGED
    base.isNullOrEmpty()->SyncDecision.CONFLICT
    local==base->SyncDecision.DOWNLOAD
    remote==base->SyncDecision.UPLOAD
    else->SyncDecision.CONFLICT
}
