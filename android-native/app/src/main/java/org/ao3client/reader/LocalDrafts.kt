package org.ao3client.reader

import org.json.JSONObject
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.file.AtomicMoveNotSupportedException
import java.security.MessageDigest

internal fun recoverableDraftField(name:String)=Regex("^(?:work|chapter|comment|collection|series)(?:\\[[A-Za-z0-9_]+\\])*\\[(?:title|content|summary|notes|endnotes|description|rating_string|archive_warning_ids|category_ids|fandom_string|relationship_string|character_string|freeform_string|tag_string|restricted|anonymous|unrevealed|hidden|moderated|language_id|pseud_ids|pseud_id|complete|expected_number_of_chapters)\\](?:\\[\\])?$").matches(name)
internal data class LocalDraft(val owner:String,val target:String,val fields:Map<String,List<String>>,val uncertain:Boolean=false)
internal class LocalDrafts(private val root:File) {
    private fun file(owner:String,target:String):File {val hash=MessageDigest.getInstance("SHA-256").digest((owner+"\u0000"+target).toByteArray()).joinToString(""){"%02x".format(it)};return File(root,"$hash.json")}
    @Synchronized fun save(draft:LocalDraft){
        val safe=draft.fields.filterKeys(::recoverableDraftField);val destination=file(draft.owner,draft.target)
        if(safe.values.all{it.all(String::isBlank)}){destination.delete();return}
        val values=JSONObject();safe.forEach{(key,value)->values.put(key,JSONArray(value))}
        val bytes=JSONObject().put("owner",draft.owner).put("target",draft.target).put("fields",values).put("uncertain",draft.uncertain).toString().toByteArray()
        require(bytes.size<=8*1024*1024){"This draft exceeds the 8 MB recovery limit. Save a separate copy."}
        require(root.listFiles().orEmpty().filter{it!=destination && it.name.endsWith(".json")}.sumOf{it.length()}+bytes.size<=32*1024*1024){"Draft recovery storage is full. Export or discard an older draft."}
        check(root.isDirectory || root.mkdirs()){"Could not create draft recovery storage"}
        val temp=File(root,destination.name+".tmp")
        try{FileOutputStream(temp).use{it.write(bytes);it.fd.sync()};try{Files.move(temp.toPath(),destination.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING)}catch(_:AtomicMoveNotSupportedException){Files.move(temp.toPath(),destination.toPath(),StandardCopyOption.REPLACE_EXISTING)}}finally{temp.delete()}
    }
    @Synchronized fun load(owner:String,target:String):LocalDraft? {
        val f=file(owner,target);if(!f.exists())return null
        require(f.length()<=8*1024*1024){"Saved draft is too large"}
        try {val j=JSONObject(f.readText());require(j.getString("owner")==owner && j.getString("target")==target){"Saved draft belongs to another editor"};val fields=j.getJSONObject("fields")
        return LocalDraft(owner,target,fields.keys().asSequence().filter(::recoverableDraftField).associateWith{key->fields.getJSONArray(key).let{a->(0 until a.length()).map{a.getString(it)}}},j.optBoolean("uncertain"))
        }catch(e:Exception){check(f.renameTo(File(root,f.name+".corrupt-"+System.currentTimeMillis()))){"A damaged draft could not be preserved"};error("A damaged local draft was preserved separately. Save a separate copy of your current text.")}
    }
    @Synchronized fun remove(owner:String,target:String){val f=file(owner,target);check(!f.exists() || f.delete()){"Could not remove saved draft"}}
    @Synchronized fun size():Long=root.listFiles().orEmpty().filter{it.name.endsWith(".json")}.sumOf{it.length()}
    @Synchronized fun export(owner:String):JSONObject {
        val drafts=JSONArray();root.listFiles().orEmpty().filter{it.name.matches(Regex("[0-9a-f]{64}\\.json"))}.forEach{file->
            val record=runCatching{JSONObject(file.readText())}.getOrNull() ?: return@forEach
            if(record.optString("owner")==owner){val fields=record.optJSONObject("fields") ?: return@forEach;val safe=JSONObject();fields.keys().asSequence().filter(::recoverableDraftField).forEach{safe.put(it,fields.getJSONArray(it))};drafts.put(JSONObject().put("target",record.optString("target")).put("fields",safe).put("uncertain",record.optBoolean("uncertain")))}
        };return JSONObject().put("format","ao3-client-local-drafts").put("version",1).put("drafts",drafts)
    }
    @Synchronized fun writing(owner:String):List<LocalDraft> = root.listFiles().orEmpty().filter{it.name.matches(Regex("[0-9a-f]{64}\\.json"))}.sortedByDescending{it.lastModified()}.mapNotNull{file->val value=runCatching{JSONObject(file.readText())}.getOrNull() ?: return@mapNotNull null;val target=value.optString("target");if(value.optString("owner")==owner && target.matches(Regex("writing\\|[0-9a-f-]{36}")))load(owner,target) else null}
    @Synchronized fun clear(owner:String){root.listFiles().orEmpty().filter{it.name.matches(Regex("[0-9a-f]{64}\\.json"))}.forEach{file->if(runCatching{JSONObject(file.readText()).optString("owner")==owner}.getOrDefault(false))check(file.delete()){"Could not remove saved draft"}}}
}
