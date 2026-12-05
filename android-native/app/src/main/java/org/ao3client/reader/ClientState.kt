package org.ao3client.reader

import android.app.Application
import android.content.Context
import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.io.File

internal fun validAlignment(value: String) = value.takeIf { it in listOf("left","justify","center","right") } ?: "left"

data class Preferences(val language: String = "en", val filterLanguage: Boolean = false, val service: String = "", val apiKey: String = "", val fontSize: Int = 19, val theme: String = "light", val fontFamily: String = "serif", val lineSpacing: Float = 1.6f, val margin: Int = 24, val alignment: String = "left", val useImportedFontInInterface: Boolean = true, val useAppSkinColors:Boolean = true)

class ClientState @JvmOverloads constructor(app: Application, checkSession: Boolean = true, archiveFactory:(android.content.SharedPreferences)->Archive={Archive(it)}) : AndroidViewModel(app) {
    val storage = app.getSharedPreferences("native-reader", Context.MODE_PRIVATE)
    private val archive = archiveFactory(storage)
    internal var inboxAlerts by mutableStateOf(storage.getBoolean("inboxAlerts",false));private set
    private var inboxRevision by mutableStateOf(0)
    private val inboxListener=android.content.SharedPreferences.OnSharedPreferenceChangeListener{_,key->if(key?.startsWith("inbox-")==true)inboxRevision++}
    init {storage.registerOnSharedPreferenceChangeListener(inboxListener)}
    internal val inboxUnread:Int? get(){inboxRevision;return InboxAlerts.count(storage,username)}
    internal fun inboxAlerts(enabled:Boolean){inboxAlerts=enabled;storage.edit().putBoolean("inboxAlerts",enabled).apply();if(!enabled)InboxAlerts.clear(getApplication());InboxAlerts.schedule(getApplication())}
    private var inboxPoll:Job?=null
    internal fun startInboxChecks(){inboxPoll?.cancel();inboxPoll=viewModelScope.launch{while(isActive){checkInbox();delay(InboxAlerts.interval)}}}
    internal fun stopInboxChecks(){inboxPoll?.cancel();inboxPoll=null}
    internal suspend fun checkInbox(){val user=username ?: return;try{InboxAlerts.check(getApplication(),storage,archive,user)}catch(e:CancellationException){throw e}catch(_:Exception){}}
    private val localDrafts=LocalDrafts(File(app.filesDir,"drafts"))
    private val pendingDrafts=mutableMapOf<String,LocalDraft>()
    private val draftJobs=mutableMapOf<String,Job>()
    private fun queueDraft(draft:LocalDraft){
        val key=draft.owner+"|"+draft.target;pendingDrafts[key]=draft;draftJobs.remove(key)?.cancel()
        draftJobs[key]=viewModelScope.launch{delay(300);try{withContext(Dispatchers.IO+ArchiveRequestContext()){localDrafts.save(draft)};if(pendingDrafts[key]===draft)pendingDrafts.remove(key)}catch(e:CancellationException){throw e}catch(e:Exception){error=e.message}}
    }
    internal fun flushDrafts():Boolean {var ok=true;for((key,draft) in pendingDrafts.toMap())try{localDrafts.save(draft);if(pendingDrafts[key]===draft)pendingDrafts.remove(key)}catch(e:Exception){ok=false;error=e.message};return ok}
    internal var followingFeeds by mutableStateOf(runCatching{org.json.JSONArray(storage.getString("followingFeeds","[]")).let{array->(0 until minOf(array.length(),20)).mapNotNull{followingFeedPath(array.optString(it))}.distinct()}}.getOrDefault(emptyList()));private set
    internal var followingUpdates by mutableStateOf(readFeedUpdates(storage.getString("followingUpdates","[]").orEmpty()));private set
    var feedsRefreshed by mutableStateOf(storage.getLong("feedsRefreshed",0));private set
    fun addFollowingFeed(value:String){val path=followingFeedPath(value);if(path==null){error="Enter an AO3 tag feed URL.";return};if(followingFeeds.size>=20){error="Up to 20 feeds can be saved.";return};followingFeeds=(followingFeeds+path).distinct();storage.edit().putString("followingFeeds",org.json.JSONArray(followingFeeds).toString()).apply()}
    fun removeFollowingFeed(path:String){followingFeeds=followingFeeds-path;followingUpdates=followingUpdates.filter{it.feed!=path};storage.edit().putString("followingFeeds",org.json.JSONArray(followingFeeds).toString()).putString("followingUpdates",feedUpdatesJson(followingUpdates)).apply()}
    fun refreshFollowing(){if(followingFeeds.isEmpty())return;if(System.currentTimeMillis()-feedsRefreshed<60000){notice="Feeds were checked less than a minute ago.";return};val paths=followingFeeds.toList();load{val values=withContext(Dispatchers.IO+ArchiveRequestContext()){paths.flatMap{archive.followingFeed(it)}};followingUpdates=values.filter{it.feed in followingFeeds}.sortedByDescending{it.updated}.distinctBy{it.target}.take(200);feedsRefreshed=System.currentTimeMillis();storage.edit().putString("followingUpdates",feedUpdatesJson(followingUpdates)).putLong("feedsRefreshed",feedsRefreshed).apply()}}
    internal var newsPage by mutableStateOf<ToolPage?>(null);private set
    private var newsOwner:String?=null
    fun loadNews(force:Boolean=false,path:String="/admin_posts"){val owner=username.orEmpty();val route=NativeTools.route(path,owner)?.takeIf{java.net.URI(Archive.BASE).resolve(it).path=="/admin_posts"} ?: return;if(!force && newsPage?.source==route && newsOwner==owner)return;newsOwner=owner;load{val page=withContext(Dispatchers.IO+ArchiveRequestContext()){archive.toolsPage(route,owner)};if(owner==username.orEmpty())newsPage=page}}
    internal var writingDrafts by mutableStateOf<List<LocalDraft>>(emptyList());private set
    var writingId by mutableStateOf<String?>(null);private set
    var writingTitle by mutableStateOf("");private set
    var writingBody by mutableStateOf("");private set
    var writingSummary by mutableStateOf("");private set
    private var writingOwner:String?=null
    private var writingForPosting:LocalDraft?=null
    private var writingReplaceAllowed=false
    fun cancelWritingPreparation(){writingReplacePrompt=false;writingForPosting=null;writingReplaceAllowed=false}
    private fun refreshWriting(){val owner=username.orEmpty();viewModelScope.launch{try{val drafts=withContext(Dispatchers.IO){localDrafts.writing(owner)};if(owner==username.orEmpty())writingDrafts=drafts}catch(e:Exception){if(e is CancellationException)throw e;error=e.message}}}
    fun openWriting(){if(writingOwner!=username.orEmpty()){writingId=null;writingTitle="";writingBody="";writingSummary="";writingDrafts=emptyList();writingOwner=username.orEmpty()};flushDrafts();navigate("writing");refreshWriting()}
    fun newWriting(title:String="Untitled draft",body:String=""){if(!flushDrafts())return;writingOwner=username.orEmpty();writingId=java.util.UUID.randomUUID().toString();writingTitle=title;writingBody=body;writingSummary="";persistWriting();flushDrafts();navigate("writing")}
    fun editWriting(title:String=writingTitle,body:String=writingBody,summary:String=writingSummary){if(writingOwner!=username.orEmpty())return;writingTitle=title;writingBody=body;writingSummary=summary;persistWriting()}
    private fun writingSnapshot()=LocalDraft(writingOwner.orEmpty(),"writing|"+writingId,mapOf("work[title]" to listOf(writingTitle),"work[content]" to listOf(writingBody),"work[summary]" to listOf(writingSummary)))
    private fun persistWriting(){if(writingId!=null)queueDraft(writingSnapshot())}
    internal fun selectWriting(draft:LocalDraft){if(draft.owner!=username.orEmpty() || !flushDrafts())return;writingOwner=draft.owner;writingId=draft.target.substringAfter('|');writingTitle=draft.fields["work[title]"]?.firstOrNull().orEmpty();writingBody=draft.fields["work[content]"]?.firstOrNull().orEmpty();writingSummary=draft.fields["work[summary]"]?.firstOrNull().orEmpty()}
    fun closeWriting(){if(!flushDrafts())return;writingId=null;refreshWriting()}
    internal fun removeWriting(draft:LocalDraft){if(draft.owner!=username.orEmpty())return;discardDraft(draft.owner,draft.target);refreshWriting();if("writing|"+writingId==draft.target)writingId=null}
    var writingReplacePrompt by mutableStateOf(false)
    fun prepareWriting(replace:Boolean=false){if(LocalDraftImages.contains(writingBody) || LocalDraftImages.contains(writingSummary)){error=LocalDraftImages.postingMessage;return};if(username==null){error="Sign in before preparing a work for AO3.";return};if(writingId==null || writingOwner!=username.orEmpty() || !flushDrafts())return;if(!replace && toolPage?.source=="/works/new" && NativeTools.dirty(toolPage,toolDraft,toolUploads)){writingReplacePrompt=true;return};writingReplacePrompt=false;writingReplaceAllowed=replace;writingForPosting=writingSnapshot();showTools("/works/new");if(screen!="nativeTools")writingForPosting=null else toolPage?.takeIf{it.source=="/works/new"}?.let(::applyWritingToForm)}
    private fun applyWritingToForm(page:ToolPage){val draft=writingForPosting ?: return;if(page.source.substringBefore('?')!="/works/new")return;if(draft.owner!=username.orEmpty()){cancelWritingPreparation();return};if(!writingReplaceAllowed && NativeTools.dirty(page,toolDraft,toolUploads)){writingReplacePrompt=true;return};writingForPosting=null;writingReplaceAllowed=false;val form=page.forms.firstOrNull{f->f.fields.any{it.name.startsWith("work[") && it.name.endsWith("[title]")}} ?: return
        for(field in form.fields){val value=when{field.name=="work[title]"->draft.fields["work[title]"];field.name=="work[summary]"->draft.fields["work[summary]"];field.name.endsWith("[content]") && (field.name.startsWith("work[") || field.name.startsWith("chapter["))->draft.fields["work[content]"];else->null};if(value!=null)editToolField(form.key,field.name,value)};notice="Draft ready for review"
    }
    private fun discardDraft(owner:String,target:String){val key=owner+"|"+target;draftJobs.remove(key)?.cancel();pendingDrafts.remove(key);localDrafts.remove(owner,target)}
    internal fun savedDraftBytes()=localDrafts.size()
    internal fun discardAllDrafts(){
        if(toolSending || commentSending)return
        val owner=username.orEmpty();for((key,draft) in pendingDrafts.toMap())if(draft.owner==owner){draftJobs.remove(key)?.cancel();pendingDrafts.remove(key)}
        localDrafts.clear(owner);writingId=null;writingDrafts=emptyList();clearTools();commentForm=null;commentDraft="";notice="Local drafts discarded"
    }
    internal fun importedFontBytes()=File(getApplication<Application>().filesDir,"fonts").walkTopDown().filter{it.isFile}.sumOf{it.length()}
    internal fun exportLocalDrafts(owner:String,openStream:()->java.io.OutputStream)=load {
        check(owner==username.orEmpty()){"The account changed. Start the export again."};check(flushDrafts()){"Could not save pending drafts"}
        withContext(Dispatchers.IO+ArchiveRequestContext()){val snapshot=localDrafts.export(owner).toString();currentCoroutineContext().ensureActive();check(owner==username.orEmpty()){"The account changed. Start the export again."};openStream().use{it.write(snapshot.toByteArray())}};notice="Local drafts exported"
    }
    internal fun removeAllOffline()=load {withContext(Dispatchers.IO+ArchiveRequestContext()){library.entries().filter{it.offline}.forEach{library.removeOffline(it.fic.id)}};refreshLibrary();notice="Offline copies removed. Bookmarks and reading positions kept."}
    private fun commentDraftOwner(form:CommentForm)=if(form.guest) "" else form.actor.ifEmpty{username.orEmpty()}
    private fun commentDraftTarget(form:CommentForm)= "comment|$commentsWork|${form.action}|${form.context}|${form.editing}"
    private fun persistCommentDraft(uncertain:Boolean=commentUncertain){val form=commentForm ?: return;queueDraft(LocalDraft(commentDraftOwner(form),commentDraftTarget(form),mapOf("comment[content]" to listOf(commentDraft),"comment[pseud_id]" to listOf(commentPseud)),uncertain))}
    internal fun selectCommentPseud(id:String){commentPseud=id;persistCommentDraft()}
    internal fun editCommentDraft(text:String){commentDraft=text;persistCommentDraft()}
    private fun recoverCommentDraft(form:CommentForm){
        flushDrafts();val draft=localDrafts.load(commentDraftOwner(form),commentDraftTarget(form)) ?: return
        commentDraft=draft.fields["comment[content]"]?.firstOrNull().orEmpty();commentUncertain=draft.uncertain
        draft.fields["comment[pseud_id]"]?.firstOrNull()?.let{saved->if(!form.guest)commentPseud=saved.takeIf{id->form.pseuds.any{it.first==id}}.orEmpty()}
        notice=if(draft.uncertain)"Recovered comment. It may already have been sent; check AO3 before posting again." else "Recovered unsent comment"
        if(!form.guest && form.pseuds.isNotEmpty() && commentPseud.isBlank())notice=notice+" Choose an available pseud before posting."
    }
    private fun toolDraftTarget(form:ToolForm)="tools|${form.source}|${form.authorityKey.ifEmpty{form.key}}"
    internal fun allowCommentRetry(){commentUncertain=false;persistCommentDraft(false)}
    internal fun allowToolRetry(){toolUncertain=false;toolPage?.forms?.forEach{persistToolDraft(it,false)}}
    internal fun discardToolRecovery(form:ToolForm){discardDraft(username.orEmpty(),toolDraftTarget(form));notice="Local draft discarded"}
    private fun persistToolDraft(form:ToolForm,uncertain:Boolean=false){queueDraft(LocalDraft(username.orEmpty(),toolDraftTarget(form),form.fields.filter{recoverableDraftField(it.name) && it.type !in listOf("password","file")}.associate{it.name to it.values}+toolDraft[form.key].orEmpty(),uncertain))}
    private fun recoverToolDrafts(page:ToolPage){
        flushDrafts();for(form in page.forms){val saved=localDrafts.load(page.user,toolDraftTarget(form)) ?: continue
            val fields=saved.fields.filterKeys{name->form.fields.any{it.name==name && it.type!="password" && it.type!="file"}}
            if(fields.isNotEmpty()){toolDraft=toolDraft+(form.key to fields);toolUncertain=toolUncertain || saved.uncertain;notice=if(saved.uncertain)"Recovered editor. A previous submission may have completed; check AO3 before submitting again." else "Recovered local draft. Review it before submitting."}
        }
    }
    internal val localProfilePictures=LocalProfilePictures(File(getApplication<android.app.Application>().filesDir,"local-profile-pictures"))
    internal var localPictureRevision by mutableIntStateOf(0);private set
    internal var localPictureDraft by mutableStateOf<android.graphics.Bitmap?>(null);private set
    private var localPictureDraftOwner=""
    fun cancelLocalPicture(){localPictureDraft=null;localPictureDraftOwner=""}
    fun cropLocalPicture(zoom:Float,x:Float,y:Float){val image=localPictureDraft ?: return;val owner=localPictureDraftOwner;if(owner!=username){cancelLocalPicture();return};try{val r=pictureCrop(image,zoom,x,y);localProfilePictures.save(owner,android.graphics.Bitmap.createBitmap(image,r.left,r.top,r.width(),r.height()));cancelLocalPicture();localPictureRevision++;notice="Local profile picture saved."}catch(e:Exception){error=e.message ?: "Could not save this picture."}}
    internal var localPictureImporting by mutableStateOf(false);private set
    fun importLocalProfilePicture(resolver:ContentResolver,uri:Uri) {
        val owner=username ?: return
        if(localPictureImporting)return
        localPictureImporting=true
        viewModelScope.launch {
            try{withContext(Dispatchers.IO){val bytes=resolver.openInputStream(uri)?.use{input->val output=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192);while(output.size()<=8*1024*1024){val n=input.read(buffer,0,minOf(buffer.size,8*1024*1024+1-output.size()));if(n<0)break;if(n==0)continue;output.write(buffer,0,n)};output.toByteArray()} ?: error("Could not open this picture.");prepareLocalPicture(bytes)}.let{if(owner==username){localPictureDraftOwner=owner;localPictureDraft=it}}}
            catch(e:Exception){if(e is kotlinx.coroutines.CancellationException)throw e;error=e.message ?: "Could not save this picture."}
            finally{localPictureImporting=false}
        }
    }
    fun removeLocalProfilePicture(){val owner=username ?: return;localProfilePictures.remove(owner);localPictureRevision++;notice="Using your AO3 picture."}
    var loadContentImages by mutableStateOf(storage.getBoolean("loadContentImages",true));private set
    fun loadContentImages(value:Boolean){loadContentImages=value;storage.edit().putBoolean("loadContentImages",value).apply()}
    internal var accessibility by mutableStateOf(ReaderAccessibility(storage.getBoolean("accessibility.highContrast",false),storage.getBoolean("accessibility.reduceMotion",false),storage.getInt("accessibility.contrast",100),storage.getInt("accessibility.brightness",100),storage.getString("accessibility.colors","original")!!));private set
    internal fun accessibility(value:ReaderAccessibility){accessibility=value;storage.edit().putBoolean("accessibility.highContrast",value.highContrast).putBoolean("accessibility.reduceMotion",value.reduceMotion).putInt("accessibility.contrast",value.contrast).putInt("accessibility.brightness",value.brightness).putString("accessibility.colors",value.colors).apply()}
    internal val avatarCache=AvatarCache<android.graphics.Bitmap>({it.byteCount})
    internal var avatarRevision by mutableIntStateOf(0);private set
    internal var toolPage by mutableStateOf<ToolPage?>(null);private set
    internal var toolPath="";private set
    internal var toolReturn="account";private set
    internal var toolDraft by mutableStateOf<Map<String,Map<String,List<String>>>>(emptyMap());private set
    internal var toolUploads by mutableStateOf<Map<String,Map<String,ToolUpload>>>(emptyMap());private set
    internal var toolSending by mutableStateOf(false);private set
    internal var toolUncertain by mutableStateOf(false);private set
    internal var pendingTools by mutableStateOf<Pair<String,Boolean>?>(null)
    private data class ToolHistory(val page:ToolPage,val draft:Map<String,Map<String,List<String>>>,val uploads:Map<String,Map<String,ToolUpload>>,val uncertain:Boolean)
    private var toolHistory=emptyList<ToolHistory>()
    private var toolRevision=0
    private var toolJob:Job?=null
    internal var accountForm by mutableStateOf<AccountForm?>(null);private set
    internal var accountDraft by mutableStateOf<Map<String,List<String>>>(emptyMap())
    internal var accountSending by mutableStateOf(false);private set
    internal var accountUncertain by mutableStateOf(false);private set
    internal var accountFormKind="";private set
    internal var accountFormId="";private set
    internal var accountFormReturn="account";private set
    internal var pendingAccountForm by mutableStateOf<Triple<String,String,Boolean>?>(null)
    private var accountSaveRevision=0
    private var accountSaveJob:Job?=null
    var autoScrollSpeed by mutableIntStateOf(storage.getInt("autoScrollSpeed",30).coerceIn(10,120));private set
    var volumeNavigation by mutableStateOf(storage.getBoolean("volumeNavigation",false));private set
    var volumeUp by mutableIntStateOf(storage.getInt("volumeUp",-1).coerceIn(-1,1));private set
    var volumeDown by mutableIntStateOf(storage.getInt("volumeDown",1).coerceIn(-1,1));private set
    fun volumeAction(down:Boolean,value:Int){val bounded=value.coerceIn(-1,1);if(down)volumeDown=bounded else volumeUp=bounded;storage.edit().putInt(if(down)"volumeDown" else "volumeUp",bounded).apply()}
    internal fun volumeStep(down:Boolean):Int?=(if(down)volumeDown else volumeUp).takeIf{volumeNavigation && it!=0}
    var formattedReading by mutableStateOf(false)
    var keepScreenOn by mutableStateOf(storage.getBoolean("keepScreenOn",false));private set
    var tapLeft by mutableIntStateOf(storage.getInt("tapLeft",-1).coerceIn(-1,2));private set
    var tapCenter by mutableIntStateOf(storage.getInt("tapCenter",2).coerceIn(-1,2));private set
    var tapRight by mutableIntStateOf(storage.getInt("tapRight",1).coerceIn(-1,2));private set
    var tapEdge by mutableIntStateOf(storage.getInt("tapEdge",30).coerceIn(20,40));private set
    fun tapZone(region:String,value:Int) {val action=value.coerceIn(-1,2);when(region){"Left"->tapLeft=action;"Center"->tapCenter=action;"Right"->tapRight=action;else->return};storage.edit().putInt("tap$region",action).apply()}
    fun tapEdge(value:Int) {tapEdge=value.coerceIn(20,40);storage.edit().putInt("tapEdge",tapEdge).apply()}
    fun verifyNativeSession()=load {
        val previous=username;val confirmed=withContext(Dispatchers.IO+ArchiveRequestContext()){archive.session()}
        if(confirmed==null){logout();notice="AO3 reports that the native session is signed out. Sign in again."}
        else if(previous!=null && confirmed!=previous){logout();notice="The native session belongs to a different account. Sign in again."}
        else {username=confirmed;notice="AO3 verified the native sign-in as $confirmed. A work can still be unavailable or restricted."}
    }
    internal var readerOverlayOpen=false
    internal var readerStep by mutableStateOf(0L to 0);private set
    fun autoScrollSpeed(value:Int) {autoScrollSpeed=value.coerceIn(10,120);storage.edit().putInt("autoScrollSpeed",autoScrollSpeed).apply()}
    fun volumeNavigation(value:Boolean) {volumeNavigation=value;storage.edit().putBoolean("volumeNavigation",value).apply()}
    fun keepScreenOn(value:Boolean) {keepScreenOn=value;storage.edit().putBoolean("keepScreenOn",value).apply()}
    internal fun stepReading(direction:Int) {readerStep=(readerStep.first+1) to direction.coerceIn(-1,1)}

    var preferences by mutableStateOf(Preferences(storage.getString("language", "en")!!, storage.getBoolean("filterLanguage", false), storage.getString("service", "")!!, storage.getString("apiKey", "")!!, storage.getInt("fontSize", 19), storage.getString("theme", "light")!!, storage.getString("fontFamily", "serif")!!, storage.getFloat("lineSpacing", 1.6f),storage.getInt("margin",24).coerceIn(0,64),validAlignment(storage.getString("alignment","left")!!),storage.getBoolean("useImportedFontInInterface",true),storage.getBoolean("useAppSkinColors",true)))
    private val fontStore=ReaderFontStore(File(app.filesDir,"fonts"))
    internal var importedFonts by mutableStateOf(fontStore.list())
        private set
    var fontImporting by mutableStateOf(false)
        private set
    var fontError by mutableStateOf<String?>(null)
        private set
    fun importFont(resolver: ContentResolver,uri: Uri) {
        if(fontImporting)return
        fontImporting=true; fontError=null
        viewModelScope.launch {
            try {
                val font=withContext(Dispatchers.IO+ArchiveRequestContext()) {
                    val name=resolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use { cursor -> if(cursor.moveToFirst())cursor.getString(0) else null } ?: "Imported font"
                    resolver.openInputStream(uri)?.use { fontStore.import(it,name) } ?: error("Cannot read the font.")
                }
                importedFonts=fontStore.list();appearance(family=font.id);notice="Font imported."
            } catch(e: CancellationException) {throw e}
              catch(e: Exception) {fontError=e.message ?: "Could not import the font."}
            finally {fontImporting=false}
        }
    }
    fun removeFont(id: String) {
        fontError=null
        if(!fontStore.remove(id)){fontError="Could not remove the font.";return}
        importedFonts=fontStore.list();if(preferences.fontFamily==id)appearance(family="serif")
    }
    var appSkin by mutableStateOf(runCatching { AppSkin.parse(storage.getString("appSkin", "")!!.toByteArray()) }.getOrNull())
        private set
    var skinReturn="home"
    fun showSkins(){draftSkinImages=appSkin?.images.orEmpty();draftSkinLayers=appSkin?.layers.orEmpty();skinReturn=screen;navigate("skins")}
    internal var draftSkinImages by mutableStateOf(appSkin?.images.orEmpty())
    internal var draftSkinLayers by mutableStateOf(appSkin?.layers.orEmpty())
    internal var pendingSkinExport=""
    fun applySkin(skin:AppSkin?){val valid=skin?.let{AppSkin.parse(it.json().toByteArray())};appSkin=valid;storage.edit().apply{if(valid==null)remove("appSkin") else putString("appSkin",valid.json())}.apply()}
    var screen by mutableStateOf("home")
    var settingsReturn = "home"
    var query by mutableStateOf("")
    var filters by mutableStateOf<Map<String,List<String>>>(if (preferences.filterLanguage) mapOf("language_id" to listOf(preferences.language)) else emptyMap())
    var filterDraft by mutableStateOf<Map<String,List<String>>>(filters)
    private var appliedFilters = filters
    private var appliedQuery = ""
    private var searchListing by mutableStateOf<Listing?>(null)
    private var accountListing by mutableStateOf<Listing?>(null)
    val listing: Listing? get() = if(ownWorks) accountListing else searchListing
    var profile by mutableStateOf<AuthorProfile?>(null)
    var profileUser by mutableStateOf("")
    var profileTab by mutableStateOf("profile")
    var profileListing by mutableStateOf<Listing?>(null)
    var profileReturn = "details"
    var accountList by mutableStateOf("works");private set
    val accountListTitle get()=when(accountList){"history"->"AO3 reading history";"later"->"Marked for Later";else->"My works"}
    var ownWorks by mutableStateOf(false)
    var selected by mutableStateOf<Fic?>(null)
    var websiteUrl=Archive.BASE+"/"
    var websiteReturn="home"
    var websiteRevision by mutableIntStateOf(0)
    fun openWebsite(url:String) {
        if(!archiveWebsiteUrl(url)){error="This address is outside AO3.";return}
        if(screen!="website")websiteReturn=screen
        websiteUrl=url;++websiteRevision;navigate("website")
    }
    var websiteImporting by mutableStateOf(false)
    fun useWebsiteSession(header:String,agent:String,expected:String) {
        if(websiteImporting)return
        val generation=kudosGeneration;websiteImporting=true;error=null;sessionJob?.cancel()
        viewModelScope.launch {
            try {
                val user=withContext(Dispatchers.IO+ArchiveRequestContext()) {archive.useWebsiteSession(header,agent,expected)}
                if(generation!=kudosGeneration)return@launch
                ++kudosGeneration;kudosStates.clear();accountPending.clear()
                archiveBookmark=null;bookmarkSending=false;bookmarkUncertain=false;++bookmarkRevision
                commentsPage=null;commentsWork="";commentForm=null;commentDraft="";commentEmail="";++commentFormRevision
                searchListing=null;accountListing=null;archiveList=null;entitySubscriptions.clear();profile=null;profileListing=null;saveProgress();selected=null;chapters=emptyList();ownWorks=false
                clearAccountEditor();username=user;screen="account";notice="Website sign-in verified for the native reader."
            } catch(e:CancellationException) {throw e}
              catch(e:Exception) {if(generation==kudosGeneration)error=e.message ?: "Website sign-in could not be verified"}
            finally {websiteImporting=false}
        }
    }
    var archiveBookmark by mutableStateOf<ArchiveBookmarkForm?>(null)
    var bookmarkReturn="details"
    var bookmarkSending by mutableStateOf(false)
    var bookmarkUncertain by mutableStateOf(false)
    private var bookmarkRevision=0
    fun editArchiveBookmark(id:String,refresh:Boolean=false) {
        val expected=username ?: return
        if(bookmarkSending)return
        val revision=++bookmarkRevision
        if(screen!="archiveBookmark")bookmarkReturn=screen
        navigate("archiveBookmark")
        if(!refresh && archiveBookmark?.workId==id)return
        archiveBookmark=null;bookmarkUncertain=false
        load {
            val form=withContext(Dispatchers.IO+ArchiveRequestContext()) {archive.archiveBookmark(id,expected)}
            if(revision==bookmarkRevision)archiveBookmark=form
        }
    }
    fun saveArchiveBookmark(deleting:Boolean=false) {
        val draft=archiveBookmark ?: return;val expected=username ?: return
        if(bookmarkSending || bookmarkUncertain || draft.workId in accountPending)return
        val generation=kudosGeneration;val revision=bookmarkRevision
        bookmarkSending=true;accountPending[draft.workId]=true;error=null
        viewModelScope.launch {
            try {
                val result=withContext(Dispatchers.IO+ArchiveRequestContext()) {archive.saveArchiveBookmark(draft,deleting,expected)}
                if(generation!=kudosGeneration || revision!=bookmarkRevision)return@launch
                bookmarkUncertain=result.uncertain
                if(result.success) {archiveBookmark=null;if(screen=="archiveBookmark")navigate(bookmarkReturn);notice=result.message}
                else error=result.message
            } catch(e:CancellationException) {throw e}
              catch(e:Exception) {if(generation==kudosGeneration && revision==bookmarkRevision)error=e.message ?: "Bookmark could not be saved"}
            finally {if(generation==kudosGeneration) {bookmarkSending=false;accountPending.remove(draft.workId)}}
        }
    }
    val accountPending=mutableStateMapOf<String,Boolean>()
    fun setMarkedForLater(id:String,later:Boolean)=workAccountAction(id) {expected -> archive.setMarkedForLater(id,later,expected)}
    fun setWorkSubscribed(id:String,subscribed:Boolean)=workAccountAction(id) {expected -> archive.setWorkSubscribed(id,subscribed,expected)}
    private fun workAccountAction(id:String,action:(String)->String) {
        val expected=username ?: return
        if(id in accountPending)return
        error=null
        val generation=kudosGeneration
        accountPending[id]=true
        viewModelScope.launch {
            try {
                val message=withContext(Dispatchers.IO+ArchiveRequestContext()) {action(expected)}
                if(generation==kudosGeneration)notice=message
            } catch(e:CancellationException) {throw e}
              catch(e:Exception) {if(generation==kudosGeneration)error=e.message ?: "Account action unavailable"}
            finally {if(generation==kudosGeneration)accountPending.remove(id)}
        }
    }
    val kudosStates=mutableStateMapOf<String,String>()
    private var kudosGeneration=0
    fun giveKudos(id:String) {
        if(kudosStates.containsKey(id))return
        error=null
        val generation=kudosGeneration;val expected=username
        kudosStates[id]="Sending kudos…"
        viewModelScope.launch {
            try {
                val result=withContext(Dispatchers.IO+ArchiveRequestContext()) { archive.giveKudos(id,expected) }
                if(generation!=kudosGeneration)return@launch
                kudosStates[id]=if(result.success) "Kudos given" else if(result.uncertain) "Check kudos on AO3" else "Kudos unavailable"
                notice=result.message
            } catch(e:CancellationException) { if(generation==kudosGeneration)kudosStates[id]="Check kudos on AO3";throw e }
              catch(e:Exception) { if(generation==kudosGeneration) { kudosStates.remove(id);error=e.message ?: "Kudos could not be sent" } }
        }
    }
    var officialDownloads by mutableStateOf<List<OfficialDownload>?>(null)
    fun fetchOfficialDownloads(id:String)=load {
        val formats=withContext(Dispatchers.IO+ArchiveRequestContext()) { archive.downloads(id) }
        if(selected?.id==id) officialDownloads=formats
    }
    fun saveOfficialDownload(id:String,item:OfficialDownload,uri:android.net.Uri,websiteCookie:String?=null,websiteAgent:String?=null)=load {
        officialDownloads=null
        withContext(Dispatchers.IO+ArchiveRequestContext()) {
            val session=if(websiteAgent!=null)websiteCookie to websiteAgent else archive.downloadSession(item,id)
            val bytes=OfficialDownloads.fetch(item,id,session.first,session.second)
            ensureActive()
            getApplication<Application>().contentResolver.openOutputStream(uri,"w")?.use { it.write(bytes) } ?: error("Cannot save download")
        }
        notice="Saved ${item.filename}"
    }
    var chapters by mutableStateOf<List<Chapter>>(emptyList())
    var chapter by mutableIntStateOf(0)
    var translation by mutableStateOf<String?>(null)
    var translating by mutableStateOf(false)
    var translationProgress by mutableStateOf("")
    var commentsPage by mutableStateOf<CommentPage?>(null)
    var commentsWork=""
    var commentsReturn="details"
    fun showComments(workId:String,page:Int=1) {
        if(commentSending && workId!=commentsWork)return
        if(screen!="comments") { commentsReturn=screen;commentsPage=null; }
        if(commentsWork!=workId) { commentForm=null;commentDraft="";commentUncertain=false;++commentFormRevision }
        commentsWork=workId; navigate("comments")
        load { commentsPage=withContext(Dispatchers.IO+ArchiveRequestContext()) { archive.comments(workId,page) };commentUncertain=false }
    }
    var commentForm by mutableStateOf<CommentForm?>(null)
    var commentDraft by mutableStateOf("")
    var commentName by mutableStateOf("")
    var commentEmail by mutableStateOf("")
    var commentPseud by mutableStateOf("")
    var commentSending by mutableStateOf(false)
    var commentUncertain by mutableStateOf(false)
    private var commentFormRevision=0
    fun composeComment(replyId:String="") {
        if(commentSending || commentUncertain) return
        val revision=++commentFormRevision;val work=commentsWork
        load {
            val form=withContext(Dispatchers.IO+ArchiveRequestContext()) { archive.commentForm(work,replyId) }
            if(revision==commentFormRevision && work==commentsWork) {
                commentForm=form;commentDraft=form.initialText;commentPseud=form.hidden["comment[pseud_id]"].orEmpty();recoverCommentDraft(form)
            }
        }
    }
    fun manageComment(id:String,action:String) {
        if(commentSending || commentUncertain)return
        val user=username ?: return
        if(action=="Edit"){
            val revision=++commentFormRevision
            load {val form=withContext(Dispatchers.IO+ArchiveRequestContext()){archive.editComment(id,user)};if(revision==commentFormRevision && username==user){commentForm=form;commentDraft=form.initialText;commentPseud=form.hidden["comment[pseud_id]"].orEmpty();recoverCommentDraft(form)}}
        }else {
            commentSending=true;error=null;val context=commentsWork
            viewModelScope.launch {try{val result=withContext(Dispatchers.IO+ArchiveRequestContext()){archive.manageComment(id,action,user)};if(username==user && commentsWork==context && screen=="comments"){commentUncertain=result.uncertain;if(result.error.isNotBlank())error=result.error else {notice=result.notice;if(action=="Delete" && commentsWork=="comment:$id"){commentForm=null;commentDraft="";val back=commentsReturn;navigate(back);if(back=="archiveList")showArchiveList(archiveKind,archiveId,archiveList?.page ?: 1)}else showComments(commentsWork,commentsPage?.page ?: 1)}}}catch(e:Exception){if(e is CancellationException)throw e;error=e.message}finally{commentSending=false}}
        }
    }
    fun closeComment() { if(!commentSending) { ++commentFormRevision;commentForm=null } }
    fun sendComment() {
        val form=commentForm ?: return
        if(commentSending || commentUncertain || commentDraft.isBlank() || (!form.guest && form.pseuds.isNotEmpty() && commentPseud.isBlank())) return
        val work=commentsWork;val actor=username;val revision=commentFormRevision;val text=commentDraft;val pseud=commentPseud;val name=commentName;val email=commentEmail
        persistCommentDraft(true);if(!flushDrafts())return;commentSending=true;error=null
        viewModelScope.launch {
            try {
                val result=withContext(Dispatchers.IO+ArchiveRequestContext()) { archive.postComment(form,text,pseud,name,email) }
                if(work==commentsWork && actor==username && revision==commentFormRevision) {
                    commentUncertain=result.uncertain;persistCommentDraft(result.uncertain)
                    if(result.error.isNotBlank() || result.uncertain) error=result.error.ifBlank{result.notice}
                    else {discardDraft(commentDraftOwner(form),commentDraftTarget(form));notice=result.notice;commentDraft="";commentForm=null;if(screen=="comments")showComments(work,commentsPage?.page ?: 1) }
                }
            } catch(_:Exception) {
                if(work==commentsWork && actor==username && revision==commentFormRevision) { commentUncertain=true;error="Could not confirm whether the comment was posted. Refresh comments before trying again." }
            } finally { if(revision==commentFormRevision)commentSending=false }
        }
    }
    var username by mutableStateOf<String?>(archive.rememberedUsername())
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var notice by mutableStateOf<String?>(null)
    var settingsConfirmation by mutableStateOf(false)
    private var loadJob: Job? = null
    private var translateJob: Job? = null
    private var translationGeneration = 0
    var fullScreen by mutableStateOf(false)
    var textOnly by mutableStateOf(false)
    var bookMode by mutableStateOf(storage.getBoolean("bookMode", false))
    var pageAnimation by mutableStateOf(storage.getBoolean("pageAnimation", true))
    var bookOffset = -1
    fun readingMode(book: Boolean = bookMode, animation: Boolean = pageAnimation) {
        if(book != bookMode) bookOffset = -1
        bookMode=book; pageAnimation=animation
        storage.edit().putBoolean("bookMode",book).putBoolean("pageAnimation",animation).apply()
    }
    var positionIndex = 0
    var positionOffset = 0
    private val library = ReadingLibrary(File(app.filesDir, "reading-library"))
    var libraryEntries by mutableStateOf<List<LibraryEntry>>(emptyList())
    var bookmarks by mutableStateOf<List<ReadingBookmark>>(emptyList())
    var readerReturn = "details"
    var detailsReturn = "search"
    var readerRevision by mutableIntStateOf(0)
    private var requestRevision = 0
    private var sessionJob: Job? = null
    init { if(ReaderFontStore.validId(preferences.fontFamily) && importedFonts.none { it.id==preferences.fontFamily })appearance(family="serif"); if(preferences.service=="https://translate.cutie.dating") { preferences=preferences.copy(service=""); storage.edit().putString("service","").putBoolean("translationConsented",false).apply() }; refreshLibrary(); if(storage.getBoolean("resumeReader",false)) libraryEntries.firstOrNull { it.fic.id==storage.getString("lastFic","") }?.let { openLibrary(it) }; if(checkSession) sessionJob = viewModelScope.launch { try { val confirmed=withContext(Dispatchers.IO+ArchiveRequestContext()) { archive.session() };if(username!=confirmed){clearAccountEditor();accountListing=null;archiveList=null;entitySubscriptions.clear();ownWorks=false};username=confirmed } catch (_: Exception) { /* Browsing remains usable offline. */ } } }
    private fun load(block: suspend () -> Unit) {
        loadJob?.cancel(); val revision = ++requestRevision; error = null; loading = true
        loadJob = viewModelScope.launch {
            try { block() } catch (e: CancellationException) { throw e } catch (e: Exception) { error = e.message ?: "Request failed. Please try again." } finally { if (revision == requestRevision) loading = false }
        }
    }
    fun cancelLoad() { ++requestRevision; loadJob?.cancel(); loading=false }
    fun navigate(destination: String) {
        if(screen in listOf("nativeTools","comments","writing") && destination!=screen)flushDrafts()
        if(screen=="nativeTools" && destination!="nativeTools") {
            toolPage?.forms?.forEach{form->form.fields.filter{it.type=="password"}.forEach{field->editToolField(form.key,field.name,listOf(""))}}
        }
        if (screen == "reader") saveProgress()
        if(screen=="archiveList" && destination==archiveReturn) {
            if(archiveTrail.isNotEmpty()){val previous=archiveTrail.removeAt(archiveTrail.lastIndex);showArchiveList(previous.first,previous.second,previous.third);return}
            archiveOrigin?.let{origin->selected=origin.fic;chapters=origin.chapters;chapter=origin.chapter;translation=origin.translation;detailsReturn=origin.detailsReturn;readerReturn=origin.readerReturn;if(chapters.isNotEmpty())restorePosition();readerRevision++};archiveOrigin=null
        }
        if(screen=="series" && destination==seriesReturn) {
            seriesOrigin?.let { origin ->
                selected=origin.fic;chapters=origin.chapters;chapter=origin.chapter;translation=origin.translation
                detailsReturn=origin.detailsReturn;readerReturn=origin.readerReturn
                if(chapters.isNotEmpty())restorePosition()
                readerRevision++
            }
            seriesOrigin=null
        }
        if(destination in listOf("home","search","library","login"))seriesOrigin=null
        if(destination=="home" || destination=="login"){archiveList=null;archiveKind="";archiveTrail.clear();archiveOrigin=null;archiveUncertain=false}
        if (destination != "details") officialDownloads=null
        if (destination != "reader") { formattedReading=false; ++requestRevision; loadJob?.cancel(); loading = false; cancelTranslation(); fullScreen = false; textOnly = false }
        error = null
        if (destination == "filters" && screen != "filters") filterDraft = filters
        if (destination == "library" || destination == "home") refreshLibrary()
        if (destination == "settings" && screen != "skins") settingsReturn = screen
        screen = destination
        storage.edit().putBoolean("resumeReader",destination=="reader").apply()
    }
    fun search(page: Int = 1, fresh: Boolean = true) {
        if (fresh) { appliedFilters = filters; appliedQuery = query.trim(); ownWorks = false; searchListing = null }
        screen = "search"
        val account = ownWorks; val mode=accountList; val user = username; val querySnapshot = appliedQuery; val filterSnapshot = appliedFilters
        load {
            val result = withContext(Dispatchers.IO+ArchiveRequestContext()) {
                if (account) {val name=user ?: error("Please sign in first");if(mode=="works")archive.works(name,page) else archive.accountReadings(name,page,mode=="later")}
                else archive.search(querySnapshot, page, filterSnapshot)
            }
            if(account) {if(username==user && ownWorks && accountList==mode)accountListing = result} else searchListing = result
        }
    }
    internal fun profilePictureBytes(user:String,url:String?):ByteArray? {val target=url?:archive.profile(user).avatarUrl;return if(target.isEmpty())null else archive.avatar(target)}
    fun showProfile(path: String) {
        val name = Regex("/users/([A-Za-z0-9_]+)(?:/|$)").find(path)?.groupValues?.get(1)
        if(name == null) { error = "This work has no public author profile."; return }
        if(screen != "details" || detailsReturn != "profile") profileReturn = screen
        profileUser = name; profile = null; profileListing = null; profileTab = "profile"; screen = "profile"
        subscriptionState("User",name)
        load { profile = withContext(Dispatchers.IO+ArchiveRequestContext()) { archive.profile(name) } }
    }
    fun profileWorks(bookmarks: Boolean, page: Int = 1) {
        profileTab = if(bookmarks) "bookmarks" else "works"
        if(page == 1) profileListing = null
        val name = profileUser
        load { profileListing = withContext(Dispatchers.IO+ArchiveRequestContext()) { archive.authorWorks(name, page, bookmarks) } }
    }
    fun myWorks() {
        if (username == null) { navigate("login"); return }
        accountList="works";accountListing=null;ownWorks = true; search(1, false)
    }
    fun showAccountReadings(later:Boolean) {
        if(username==null){navigate("login");return}
        if(screen=="reader")saveProgress()
        cancelTranslation();accountList=if(later)"later" else "history";accountListing=null;ownWorks=true;search(1,false)
    }
    internal val entitySubscriptions=mutableStateMapOf<String,Boolean>()
    internal val entitySubscriptionPending=mutableStateMapOf<String,Boolean>()
    private val subscriptionRevisions=mutableMapOf<String,Long>()
    private fun subscriptionState(type:String,target:String) {
        val user=username ?: return;val key="$type:$target";if(entitySubscriptionPending[key]==true)return
        val revision=(subscriptionRevisions[key] ?: 0)+1;subscriptionRevisions[key]=revision
        viewModelScope.launch {try{val state=withContext(Dispatchers.IO+ArchiveRequestContext()){archive.entitySubscription(type,target,user)};if(user==username && subscriptionRevisions[key]==revision && state!=null)entitySubscriptions[key]=state}catch(e:Exception){if(e is CancellationException)throw e}}
    }
    fun setEntitySubscription(type:String,target:String,subscribed:Boolean) {
        val user=username ?: return;val key="$type:$target";if(entitySubscriptionPending[key]==true)return
        subscriptionRevisions[key]=(subscriptionRevisions[key] ?: 0)+1
        entitySubscriptionPending[key]=true
        viewModelScope.launch {try{val state=withContext(Dispatchers.IO+ArchiveRequestContext()){archive.entitySubscription(type,target,user,subscribed)};if(user==username){if(state!=null){entitySubscriptions[key]=state;notice="Subscription confirmed by AO3."}else error="AO3 does not offer a subscription here."}}catch(e:Exception){if(e is CancellationException)throw e;if(user==username){error=e.message;entitySubscriptions.remove(key)}}finally{entitySubscriptionPending.remove(key)}}
    }
    private var archiveOrigin:SeriesOrigin?=null
    private val archiveTrail=mutableListOf<Triple<String,String,Int>>()
    internal var archiveList by mutableStateOf<ArchivePage?>(null);private set
    internal var archiveKind="";private set
    internal var archiveId="";private set
    var archiveReturn="home";private set
    var archiveUncertain by mutableStateOf(false);private set
    private fun clearTools(){++toolRevision;toolJob?.cancel();toolSending=false;toolUncertain=false;toolPage=null;toolDraft=emptyMap();toolUploads=emptyMap();pendingTools=null;toolHistory=emptyList()}
    internal fun editToolField(form:String,name:String,value:List<String>){toolDraft=toolDraft+(form to (toolDraft[form].orEmpty()+(name to value)));if(recoverableDraftField(name))toolPage?.forms?.firstOrNull{it.key==form}?.let{persistToolDraft(it)}}
    internal fun addToolUpload(form:String,file:ToolUpload){if(toolPage?.user!=username.orEmpty() || toolPage?.forms?.none{f->f.key==form && f.fields.any{it.name==file.name && it.type=="file"}}!=false)return;require(toolUploads.values.sumOf{m->m.values.sumOf{it.bytes.size}}+file.bytes.size-(toolUploads[form]?.get(file.name)?.bytes?.size ?: 0)<=8*1024*1024){"Selected images are too large."};toolUploads=toolUploads+(form to (toolUploads[form].orEmpty()+(file.name to file)))}
    internal fun removeToolUpload(form:String,name:String){toolUploads=toolUploads+(form to (toolUploads[form].orEmpty()-name))}
    internal fun toolsBack(discard:Boolean=false) {
        if(toolSending){error="A request is still being sent.";return}
        val changed=NativeTools.dirty(toolPage,toolDraft,toolUploads)
        if(changed && !discard){pendingTools="@back" to false;return}
        if(discard)toolPage?.forms?.forEach{discardToolRecovery(it)}
        if(toolHistory.isNotEmpty()){val previous=toolHistory.last();toolHistory=toolHistory.dropLast(1);toolPage=previous.page;toolPath=previous.page.source;toolDraft=previous.draft;toolUploads=previous.uploads;toolUncertain=previous.uncertain} else {toolDraft=emptyMap();toolUploads=emptyMap();navigate(toolReturn)}
    }
    internal fun showTools(path:String,reload:Boolean=false,discard:Boolean=false) {
        if(path=="@back"){toolsBack(discard);return}
        if(toolSending){error="A request is still being sent.";return}
        val changed=NativeTools.dirty(toolPage,toolDraft,toolUploads)
        if(!discard && changed && reload){pendingTools=path to reload;return}
        if(discard)toolPage?.forms?.forEach{discardToolRecovery(it)}
        if(!reload && path!=toolPage?.source && toolPage!=null) {
            val safeDraft=toolDraft.mapValues{(_,values)->values.filterKeys{!it.contains("password",true)}}.filterValues{it.isNotEmpty()}
            var history=toolHistory+ToolHistory(toolPage!!,safeDraft,toolUploads,toolUncertain)
            while(history.size>12 || history.sumOf{NativeTools.memoryCost(it.page,it.draft,it.uploads)}>24L*1024*1024) {
                val index=history.indexOfFirst{!NativeTools.dirty(it.page,it.draft,it.uploads)}
                if(index<0){error="Save or discard an editor before opening more pages.";return}
                history=history.filterIndexed{i,_->i!=index}
            }
            toolHistory=history
        }
        if(screen!="nativeTools")toolReturn=screen
        navigate("nativeTools")
        if(!reload && path==toolPage?.source)return
        val user=username.orEmpty();val route=NativeTools.route(path,user) ?: run{error="This AO3 page is unavailable in native tools.";return}
        val revision=++toolRevision;toolPath=route;toolPage=null;toolDraft=emptyMap();toolUploads=emptyMap();toolUncertain=false
        load{val page=withContext(Dispatchers.IO+ArchiveRequestContext()){archive.toolsPage(route,user)};if(revision==toolRevision && user==username.orEmpty()){toolPage=page;recoverToolDrafts(page);applyWritingToForm(page)}}
    }
    internal fun addToolSection(formKey:String,sectionKey:String) {
        if(toolSending || toolUncertain)return
        val page=toolPage ?: return
        val form=page.forms.firstOrNull{it.key==formKey} ?: return
        try{val next=NativeTools.addSection(form,sectionKey,page.user);toolPage=page.copy(forms=page.forms.map{if(it.key==formKey)next else it},inProgress=true)}catch(e:Exception){error=e.message}
    }
    internal fun saveToolExport(id:String,openStream:()->java.io.OutputStream)=load {
        val file=toolPage?.download?.takeIf{it.id==id} ?: error("This export is no longer available.")
        withContext(Dispatchers.IO+ArchiveRequestContext()){openStream().use{it.write(file.bytes)}}
        notice="Export saved."
    }
    internal fun submitTool(form:ToolForm,button:ToolSubmit) {
        val page=toolPage ?: return;if(toolSending || toolUncertain || form !in page.forms)return
        persistToolDraft(form,true);if(!flushDrafts())return;val revision=++toolRevision;val draft=toolDraft[form.key].orEmpty();val uploads=toolUploads[form.key].orEmpty().values.toList();toolSending=true;error=null
        toolJob=viewModelScope.launch {
            try {
                val next=withContext(Dispatchers.IO+ArchiveRequestContext()){archive.submitTools(form,draft,button,uploads,page.user)}
                if(revision==toolRevision && page.user==username.orEmpty()){if(next.inProgress){persistToolDraft(form,false)}else discardDraft(page.user,toolDraftTarget(form));toolPage=next;toolPath=next.source;toolDraft=emptyMap();toolUploads=emptyMap();if(form.action.contains("/pseuds"))avatarRevision++}
            }catch(e:CancellationException){throw e}catch(e:ToolSubmissionUncertain){if(revision==toolRevision){toolUncertain=true;error=e.message}}catch(e:Exception){if(revision==toolRevision)error=e.message ?: "Could not open this AO3 page."}finally{if(revision==toolRevision){toolSending=false;if(form.method=="post" && (form.action.contains(Regex("/(?:changed_password|changed_username|changed_email|confirm_change_email)$"))))viewModelScope.launch {
                    try{val confirmed=withContext(Dispatchers.IO+ArchiveRequestContext()){archive.session()};if(username==page.user){val expected=draft["new_login"]?.firstOrNull().orEmpty();if(confirmed==null){clearAccountEditor();username=null;notice="AO3 signed out the native session. Sign in again to continue.";navigate("login")}else if(confirmed!=page.user){if(expected.isNotEmpty() && confirmed.equals(expected,true)){clearAccountEditor();accountListing=null;archiveList=null;entitySubscriptions.clear();ownWorks=false;username=confirmed;notice="AO3 verified your new username.";navigate("account")}else{logout();notice="The native session changed. Sign in again."}}}}catch(e:CancellationException){throw e}catch(_:Exception){}
                }}}
        }
    }
    private fun clearAccountEditor(){cancelLocalPicture();flushDrafts();++commentFormRevision;commentForm=null;commentDraft="";commentSending=false;commentsPage=null;commentsWork="";commentEmail="";commentName="";avatarCache.clear();clearTools();++accountSaveRevision;accountSaveJob?.cancel();accountForm=null;accountDraft=emptyMap();accountSending=false;accountUncertain=false;pendingAccountForm=null}
    internal fun showAccountEditor(kind:String,id:String="",reload:Boolean=false,discard:Boolean=false) {
        val user=username ?: run{navigate("login");return}
        if(accountSending){error="An account change is still being sent.";return}
        val source=try{AccountForms.source(kind,user,id)}catch(e:Exception){error="Enter a valid AO3 username or choose an available item.";return}
        val original=accountForm
        val changed=original?.fields?.any{accountDraft[it.name]!=it.values}==true
        if(!discard && changed && (reload || original?.source!=source)){pendingAccountForm=Triple(kind,id,reload);return}
        if(screen!="accountForm")accountFormReturn=screen
        navigate("accountForm")
        if(!reload && original?.source==source){return}
        accountFormKind=kind;accountFormId=id;accountForm=null;accountDraft=emptyMap();accountUncertain=false
        load {val form=withContext(Dispatchers.IO+ArchiveRequestContext()){archive.accountForm(kind,id,user)};if(user==username){accountForm=form;accountDraft=form.fields.associate{it.name to it.values}}}
    }
    internal fun saveAccountEditor() {
        val original=accountForm ?: return;if(accountSending || accountUncertain || original.user!=username)return
        val draft=accountDraft;val revision=++accountSaveRevision;accountSending=true;error=null
        accountSaveJob=viewModelScope.launch {
            try {
                val result=withContext(Dispatchers.IO+ArchiveRequestContext()){archive.saveAccountForm(original,draft)}
                if(revision!=accountSaveRevision || username!=original.user || accountForm?.source!=original.source)return@launch
                accountUncertain=result.uncertain
                if(result.success){if(original.kind=="pseud")avatarRevision++;accountForm=null;accountDraft=emptyMap();notice=result.message;if(screen=="accountForm"){navigate(accountFormReturn);if(screen=="archiveList")showArchiveList(archiveKind,archiveId,archiveList?.page ?: 1) else if(screen=="profile")showProfile("/users/$profileUser")}}
                else error=result.message
            }catch(e:CancellationException){throw e}catch(e:Exception){if(username==original.user)error=e.message ?: "Could not save this form."}finally{if(revision==accountSaveRevision)accountSending=false}
        }
    }
    internal var discoveryDraft by mutableStateOf<Map<String,Map<String,String>>>(emptyMap())
    private var discoveryApplied=emptyMap<String,Map<String,String>>()
    internal var discoveryEditing by mutableStateOf(true)
    internal fun startDiscovery(kind:String){discoveryEditing=true;showArchiveList("search:$kind",page=0)}
    internal fun submitDiscovery(){val kind=archiveKind.removePrefix("search:");discoveryApplied=discoveryApplied+(kind to discoveryDraft[kind].orEmpty());discoveryEditing=false;archiveList=null;showArchiveList(archiveKind)}
    fun showArchiveList(kind:String,id:String="",page:Int=1) {
        if(kind !in listOf("series","media","fandoms") && !kind.startsWith("search:") && username==null){navigate("login");return}
        if(screen!="archiveList"){archiveReturn=screen;archiveList=null;archiveTrail.clear();archiveOrigin=selected?.let{SeriesOrigin(it,chapters,chapter,translation,if(detailsReturn=="archiveList") "home" else detailsReturn,readerReturn)}}
        if(screen=="reader")saveProgress()
        archiveKind=kind;archiveId=id;archiveUncertain=false;navigate("archiveList")
        val user=username.orEmpty()
        if(kind.startsWith("search:")) {
            val mode=kind.removePrefix("search:")
            if(page==0){archiveList=ArchivePage(DiscoverySearch.title(mode),emptyList(),0,1);return}
            val values=discoveryApplied[mode].orEmpty()
            load {archiveList=withContext(Dispatchers.IO+ArchiveRequestContext()){archive.discovery(mode,values,page)}};return
        }
        load {val result=withContext(Dispatchers.IO+ArchiveRequestContext()){archive.archivePage(kind,user,id,page)};if(kind in listOf("series","media","fandoms") || username==user){archiveList=result;if(kind=="inbox")InboxAlerts.record(getApplication(),storage,user,result,false)}}
        if(kind=="series")subscriptionState("Series",id)
    }
    internal fun actOnInboxSelection(ids:Set<String>,label:String) {
        if(loading || archiveUncertain || archiveKind!="inbox")return
        val user=username ?: return;val page=archiveList?.page ?: return
        load {try {val result=withContext(Dispatchers.IO+ArchiveRequestContext()){archive.archiveInboxBatch(user,page,ids,label)};if(username==user){archiveList=result;InboxAlerts.record(getApplication(),storage,user,result,false);notice="Changes confirmed by AO3."}}catch(e:Exception){if(e is CancellationException)throw e;archiveUncertain=true;throw e}}
    }
    internal fun actOnArchiveEntry(entry:ArchiveEntry,label:String) {
        if(loading || archiveUncertain)return
        val user=username ?: return;val kind=archiveKind;val id=archiveId;val page=archiveList?.page ?: return
        load {
            try {val result=withContext(Dispatchers.IO+ArchiveRequestContext()){archive.archivePageAction(kind,user,id,page,entry.id,label)};if(username==user){archiveList=result;if(kind=="inbox")InboxAlerts.record(getApplication(),storage,user,result,false);notice="Change confirmed by AO3."}}
            catch(e:Exception){if(e is CancellationException)throw e;archiveUncertain=true;throw e}
        }
    }
    fun openArchiveEntry(value:String) {
        val url=runCatching{java.net.URI(Archive.BASE).resolve(value)}.getOrNull() ?: return
        if(url.scheme!="https" || url.rawUserInfo!=null || url.port !in listOf(-1,443))return
        if(url.host!="archiveofourown.org"){runCatching{getApplication<Application>().startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(url.toString())).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))};return}
        val target=url.rawPath+(url.rawQuery?.let{"?"+it} ?: "")

        when {
            target.startsWith("/works/search?")->{
                val uri=android.net.Uri.parse(target)
                for(field in listOf("fandom_names","character_names","relationship_names","freeform_names")) {
                    val tag=uri.getQueryParameter("work_search[$field]")
                    if(!tag.isNullOrBlank()){query="";filters=mapOf(field to listOf(tag));search();break}
                }
            }
            target.matches(Regex("/works/[0-9]+"))->openListedWork(target.substringAfterLast('/'))
            target.matches(Regex("/series/[0-9]+"))->{archiveList?.let{archiveTrail+=Triple(archiveKind,archiveId,it.page)};showArchiveList("series",target.substringAfterLast('/'))}
            target.matches(Regex("/media/[^/]+/fandoms"))->{archiveList?.let{archiveTrail+=Triple(archiveKind,archiveId,it.page)};showArchiveList("fandoms",target.removePrefix("/media/").removeSuffix("/fandoms"))}
            target.startsWith("/users/")->showProfile(target)
            target.matches(Regex("/comments/[0-9]+"))->showComments("comment:"+target.substringAfterLast('/'))
            target.isNotEmpty()->if(NativeTools.route(target,username.orEmpty())!=null)showTools(target)else openWebsite(Archive.BASE+target)
        }
    }
    private fun openListedWork(id:String)=load {
        val fic=withContext(Dispatchers.IO+ArchiveRequestContext()){archive.workDetails(id)}
        officialDownloads=null;selected=fic;chapters=emptyList();translation=null;detailsReturn="archiveList";readerReturn="details";screen="details"
    }
    private data class SeriesOrigin(val fic:Fic,val chapters:List<Chapter>,val chapter:Int,val translation:String?,val detailsReturn:String,val readerReturn:String)
    private var seriesOrigin:SeriesOrigin?=null
    internal var workSeries by mutableStateOf<List<SeriesNavigation>?>(null);private set
    var seriesReturn="details";private set
    fun showSeries() {
        val fic=selected ?: return
        if(screen=="reader")saveProgress()
        seriesOrigin=SeriesOrigin(fic,chapters,chapter,translation,if(detailsReturn=="series") "home" else detailsReturn,readerReturn)
        seriesReturn=screen;workSeries=null;navigate("series")
        load {workSeries=withContext(Dispatchers.IO+ArchiveRequestContext()){archive.series(fic.id)}}
    }
    fun openSeriesWork(id:String) = load {
        val fic=withContext(Dispatchers.IO+ArchiveRequestContext()){archive.workDetails(id)}
        officialDownloads=null;translation=null;selected=fic;chapters=emptyList();detailsReturn="series";readerReturn="details";screen="details"
    }
    fun showDetails(fic: Fic) { officialDownloads=null; detailsReturn = screen; readerReturn = "details"; if(selected?.id != fic.id) chapters = emptyList(); selected = fic; navigate("details") }
    fun read() {
        val fic = selected ?: return
        load {
            val result = withContext(Dispatchers.IO+ArchiveRequestContext()) { val content = library.load(fic.id) ?: archive.read(fic.id).first; library.remember(fic); content }
            chapters = result
            storage.edit().putString("lastFic",fic.id).putBoolean("resumeReader",true).apply()
            refreshLibrary(); refreshBookmarks()
            chapter = storage.getInt("progress.${fic.id}.chapter", 0).coerceIn(chapters.indices)
            restorePosition(); translation = null; formattedReading=false; screen = "reader"; fullScreen = false
        }
    }

    fun exportLibrary(openStream: () -> java.io.OutputStream, includeDownloads:Boolean = true) = load {
        saveProgress()
        withContext(Dispatchers.IO+ArchiveRequestContext()) { openStream().bufferedWriter().use { val data=LibraryBackup.snapshot(library,storage,includeDownloads).toString(); require(data.toByteArray(Charsets.UTF_8).size<=LibraryBackup.MAX_BYTES) { "Backup exceeds 100 MB. Export reading data without downloads, and save large fics separately as text." }; it.write(data) } }
        notice="Library backup exported."
    }
    fun importLibrary(openStream: () -> java.io.InputStream) = load {
        withContext(Dispatchers.IO+ArchiveRequestContext()) { openStream().use {
            val bytes=readBackupBytes(it); require(bytes.size<=LibraryBackup.MAX_BYTES) { "Backup exceeds 100 MB" }
            LibraryBackup.merge(JSONObject(String(bytes,Charsets.UTF_8)),library,storage)
        } }
        refreshLibrary(); refreshBookmarks(); notice="Library backup imported."
    }
    fun refreshLibrary() { try { libraryEntries = library.entries(); if(java.io.File(getApplication<Application>().filesDir,"reading-library").listFiles().orEmpty().any { it.name.contains(".corrupt-") } && !storage.getBoolean("recoveryNoticeShown",false)) { notice="Some damaged library data was preserved and recovered where possible. Check your bookmarks and keep a backup."; storage.edit().putBoolean("recoveryNoticeShown",true).apply() } } catch(e: Exception) { error = e.message } }
    fun openLibrary(entry: LibraryEntry) { val origin=if(screen=="home")"home" else "library"; selected = entry.fic; readerReturn = origin; read() }
    fun saveOffline(images:Boolean=false) {
        val fic = selected ?: return; val content = chapters
        if(content.isEmpty()) return
        load { val saved=withContext(Dispatchers.IO+ArchiveRequestContext()) { val context=currentCoroutineContext();val saved=if(images)cacheChapterImages(content){url->context.ensureActive();fetchReadingImage(url)} else content;context.ensureActive();library.saveOffline(fic, saved);saved }; if(selected?.id==fic.id)chapters=saved; refreshLibrary();notice="Saved offline" }
    }
    fun favorite(ficId: String, value: Boolean) { try { library.favorite(ficId, value); refreshLibrary() } catch(e: Exception) { error = e.message } }
    fun updateOffline(entry:LibraryEntry)=load {
        val downloaded=withContext(Dispatchers.IO+ArchiveRequestContext()){
            val current=archive.workDetails(entry.fic.id);val content=archive.read(entry.fic.id).first
            val images=entry.includesImages || library.load(entry.fic.id).orEmpty().any{it.html.contains("data:image/")}
            val saved=if(images)cacheChapterImages(content){fetchReadingImage(it)} else content
            currentCoroutineContext().ensureActive();library.saveOffline(current,saved);current to saved
        }
        if(selected?.id==entry.fic.id){saveProgress();selected=downloaded.first;chapters=downloaded.second;chapter=chapter.coerceIn(chapters.indices);restorePosition()}
        refreshLibrary();notice="Offline copy updated"
    }
    fun clearAvatarCache(){avatarCache.clear();avatarRevision++;notice="Profile picture cache cleared"}
    fun removeOffline(ficId: String) { try { library.removeOffline(ficId); refreshLibrary() } catch(e: Exception) { error = e.message } }
    fun saveLocalWorkBookmark(fic:Fic,notes:String,tags:String,download:Boolean)=load {
        withContext(Dispatchers.IO){library.localBookmark(fic,true,notes.trim(),tags.trim())};refreshLibrary()
        if(download)withContext(Dispatchers.IO+ArchiveRequestContext()) {
            if(library.load(fic.id)==null){val content=if(selected?.id==fic.id && chapters.isNotEmpty())chapters else archive.read(fic.id).first;library.saveOffline(fic,content)}
        };refreshLibrary();notice="Local bookmark saved."
    }
    fun removeLocalWorkBookmark(fic:Fic){try{library.localBookmark(fic,false);refreshLibrary()}catch(e:Exception){error=e.message}}
    fun refreshBookmarks() { try { bookmarks = selected?.let { library.bookmarks(it.id) }.orEmpty() } catch(e: Exception) { error = e.message } }
    fun addBookmark(title: String) {
        val fic = selected ?: return
        try { library.addBookmark(fic.id, title, chapter, positionIndex, positionOffset, if(bookMode) bookOffset else -1, readingFraction(translation ?: chapters[chapter].text,positionIndex,if(bookMode) bookOffset else -1)); refreshBookmarks() } catch(e: Exception) { error = e.message }
    }
    fun removeBookmark(bookmark: ReadingBookmark) { val fic = selected ?: return; try { library.removeBookmark(fic.id, bookmark.id); refreshBookmarks() } catch(e: Exception) { error = e.message } }
    fun jumpBookmark(bookmark: ReadingBookmark) {
        if(bookmark.chapter !in chapters.indices) return
        saveProgress(); cancelTranslation(); translation = null; chapter = bookmark.chapter
        positionIndex = bookmark.index; positionOffset = bookmark.offset; bookOffset = bookmark.bookOffset
        if(bookmark.fraction in 0.0..1.0 && bookmark.index==0 && bookmark.offset==0) {
            val text=chapters[chapter].text
            if(bookOffset<0) bookOffset=(text.length*bookmark.fraction).toInt()
            positionIndex=paragraphStarts(text).indexOfLast { it<=bookOffset }.coerceAtLeast(0)
        }
        readerRevision++
    }
    fun changeChapter(index: Int, fromEnd: Boolean = false) {
        if (index !in chapters.indices) return
        saveProgress(); cancelTranslation(); chapter = index; translation = null
        positionIndex = 0; positionOffset = 0; bookOffset = 0
        if(fromEnd) { bookOffset = (chapters[index].text.length - 1).coerceAtLeast(0); positionIndex = 0; positionOffset = 0 }
        readerRevision++
    }
    fun closeFormattedReading() {formattedReading=false;restorePosition();readerRevision++}
    internal fun formattedProgress(fraction:Double) {
        if(!formattedReading || selected==null || chapter !in chapters.indices || !fraction.isFinite())return
        val text=chapters[chapter].text;bookOffset=(text.length*fraction.coerceIn(0.0,1.0)).toInt()
        positionIndex=paragraphStarts(text).indexOfLast{it<=bookOffset}.coerceAtLeast(0);positionOffset=0;saveProgress()
    }
    fun restorePosition() {
        val key = "progress.${selected?.id}.$chapter"
        bookOffset = storage.getInt("$key.bookOffset", -1)
        positionIndex = storage.getInt("$key.index", 0); positionOffset = storage.getInt("$key.offset", 0)
        if(bookOffset<0 && positionIndex==0 && positionOffset==0 && storage.contains("$key.fraction")) {
            val text=chapters[chapter].text; bookOffset=(storage.getFloat("$key.fraction",0f)*text.length).toInt().coerceIn(0,text.length)
            val starts=Regex("""\n\s*\n""").findAll(text).map { it.range.last+1 }.toList()
            positionIndex=starts.count { it<=bookOffset }; positionOffset=0
        }
    }
    fun saveProgress() {
        if (selected == null || chapters.isEmpty()) return
        val key = "progress.${selected!!.id}.$chapter"
        storage.edit().putString("lastFic",selected!!.id).putBoolean("resumeReader",screen=="reader").putInt("progress.${selected!!.id}.chapter", chapter).putInt("$key.bookOffset", bookOffset).putInt("$key.index", positionIndex).putInt("$key.offset", positionOffset).putFloat("$key.fraction",readingFraction(translation ?: chapters[chapter].text,positionIndex,if(bookMode) bookOffset else -1).toFloat()).apply()
    }
    fun restart() {
        selected?.let { fic -> storage.edit().also { edit -> storage.all.keys.filter { it.startsWith("progress.${fic.id}.") }.forEach { edit.remove(it) } }.apply() }
        cancelTranslation(); chapter = 0; positionIndex = 0; positionOffset = 0; bookOffset = 0; translation = null; readerRevision++
    }
    fun login(name: String, password: String) = load {
        ++kudosGeneration;kudosStates.clear();accountPending.clear();archiveBookmark=null;bookmarkSending=false;bookmarkUncertain=false;++bookmarkRevision
        sessionJob?.cancel()
        val editor=toolPage;val editorHistory=toolHistory;val editorDraft=toolDraft;val editorUploads=toolUploads;val uncertain=toolUncertain
        val confirmed=withContext(Dispatchers.IO+ArchiveRequestContext()) { archive.login(name.trim(), password) };clearAccountEditor();accountListing=null;archiveList=null;entitySubscriptions.clear();ownWorks=false;username=confirmed;if(InboxAlerts.foreground)startInboxChecks()
        val writing=editor!=null && editor.user==confirmed && editor.forms.any{form->form.fields.any{field->field.name.startsWith("work[") || field.name.startsWith("chapter[") || field.name.startsWith("collection[") || field.name.startsWith("series[")}} && (editor.inProgress || editorDraft.isNotEmpty() || editorUploads.isNotEmpty() || editorHistory.any{it.page.user==confirmed && (it.page.inProgress || it.draft.isNotEmpty() || it.uploads.isNotEmpty())})
        if(writing){toolHistory=editorHistory.filter{it.page.user==confirmed};toolPage=editor;toolPath=editor!!.source;toolDraft=editorDraft.mapValues{(_,fields)->fields.filterKeys{!it.contains("password",true)}};toolUploads=editorUploads;toolUncertain=uncertain;screen="nativeTools";notice="Signed in. Your unsaved editor was kept."}else screen = "home"
    }
    fun logout() { InboxAlerts.clear(getApplication()); cancelWritingPreparation();clearAccountEditor(); entitySubscriptions.clear();entitySubscriptionPending.clear();++kudosGeneration;kudosStates.clear();accountPending.clear();archiveBookmark=null;bookmarkSending=false;bookmarkUncertain=false;++bookmarkRevision;sessionJob?.cancel(); loadJob?.cancel(); archive.logout(); username = null; commentsPage=null; commentsWork="";commentForm=null;commentDraft="";commentEmail="";++commentFormRevision; searchListing = null; accountListing = null; archiveList=null;selected = null; chapters = emptyList(); ownWorks = false; navigate("home") }
    suspend fun suggestions(type: String, term: String) = withContext(Dispatchers.IO+ArchiveRequestContext()) { archive.suggest(type, term) }
    fun savePreferences(value: Preferences) {
        val code = value.language.trim().lowercase()
        if (!code.matches(Regex("[a-z]{2,3}(?:-[a-z]{2,4})?")) || (value.service.isNotBlank() && !validTranslationService(value.service.trim()))) { error = "Enter a language code and an HTTPS translation URL, or leave it blank. HTTP is allowed for localhost only."; return }
        if(preferences.service!=value.service.trim()) storage.edit().putBoolean("translationConsented",false).apply()
        preferences = value.copy(language = code, service = value.service.trim(), lineSpacing = value.lineSpacing.coerceIn(1.2f, 2.2f),margin=value.margin.coerceIn(0,64),alignment=validAlignment(value.alignment))
        storage.edit().putString("language", code).putBoolean("filterLanguage", value.filterLanguage).putString("service", value.service.trim()).putString("apiKey", value.apiKey).putInt("fontSize", value.fontSize).putString("theme", value.theme).putString("fontFamily", value.fontFamily).putFloat("lineSpacing", value.lineSpacing.coerceIn(1.2f, 2.2f)).putInt("margin",preferences.margin).putString("alignment",preferences.alignment).putBoolean("useImportedFontInInterface",preferences.useImportedFontInInterface).putBoolean("useAppSkinColors",preferences.useAppSkinColors).apply()
        filters = if (value.filterLanguage) filters + ("language_id" to listOf(code)) else filters - "language_id"
        cancelTranslation(); translation = null; error = null; screen = settingsReturn
        settingsConfirmation = true
    }
    fun appearance(theme: String = preferences.theme, family: String = preferences.fontFamily, spacing: Float = preferences.lineSpacing, margin: Int = preferences.margin, alignment: String = preferences.alignment, useAppSkinColors:Boolean = if(theme==preferences.theme)preferences.useAppSkinColors else false) {
        preferences = preferences.copy(theme = theme, fontFamily = family, lineSpacing = spacing.coerceIn(1.2f, 2.2f),margin=margin.coerceIn(0,64),alignment=validAlignment(alignment),useAppSkinColors=useAppSkinColors)
        storage.edit().putString("theme", preferences.theme).putString("fontFamily", preferences.fontFamily).putFloat("lineSpacing", preferences.lineSpacing).putInt("margin",preferences.margin).putString("alignment",preferences.alignment).putBoolean("useAppSkinColors",preferences.useAppSkinColors).apply()
    }
    fun interfaceFont(enabled: Boolean) {
        preferences=preferences.copy(useImportedFontInInterface=enabled)
        storage.edit().putBoolean("useImportedFontInInterface",enabled).apply()
    }
    fun fontSize(value: Int) {
        preferences = preferences.copy(fontSize = value.coerceIn(14, 32))
        storage.edit().putInt("fontSize", preferences.fontSize).apply()
    }
    fun cancelTranslation() { translationGeneration++; translateJob?.cancel(); translating = false; translationProgress = "" }
    fun original() { cancelTranslation(); translation = null }
    fun translate() {
        if (translating) { cancelTranslation(); return }
        if (chapters.isEmpty()) return
        if(!validTranslationService(preferences.service)) { error="Configure a trusted HTTPS LibreTranslate service in Reading settings first."; return }
        val generation=++translationGeneration
        val text = chapters[chapter].text; val prefs = preferences
        translateJob = viewModelScope.launch {
            translating = true; error = null
            try {
                val pieces = translationChunks(text)
                val result = StringBuilder()
                for ((i, piece) in pieces.withIndex()) {
                    ensureActive(); translationProgress = "Translating ${i + 1} of ${pieces.size}"
                    if(i > 0) result.append("\n")
                    result.append(withContext(Dispatchers.IO+ArchiveRequestContext()) {
                        val base = URL(prefs.service)
                        val endpoint = if (base.path.trim('/').endsWith("translate")) base else URL(prefs.service.trimEnd('/') + "/translate")
                        val connection = endpoint.openConnection() as HttpURLConnection
                        try {
                            connection.instanceFollowRedirects = false; connection.connectTimeout = 15000; connection.readTimeout = 45000
                            connection.requestMethod = "POST"; connection.doOutput = true
                            connection.setRequestProperty("Content-Type", "application/json")
                            val body = JSONObject().put("q", piece).put("source", "auto").put("target", prefs.language).put("format", "text")
                            if (prefs.apiKey.isNotBlank()) body.put("api_key", prefs.apiKey)
                            // This connection has no AO3 cookie manager or headers.
                            connection.outputStream.use { it.write(body.toString().toByteArray()) }
                            val status = connection.responseCode
                            val response = (if (status >= 400) connection.errorStream else connection.inputStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
                            if (status !in 200..299) error("Translation service returned HTTP $status")
                            val json = JSONObject(response)
                            if (json.has("error")) error(json.getString("error"))
                            json.optString("translatedText").ifBlank { error("Translation service returned no text") }
                        } finally { connection.disconnect() }
                    })
                }
                translation = result.toString()
            } catch (e: CancellationException) { throw e } catch (e: Exception) { error = e.message ?: "Translation failed" } finally { if(generation==translationGeneration) { translating = false; translationProgress = "" } }
        }
    }
    override fun onCleared() {storage.unregisterOnSharedPreferenceChangeListener(inboxListener);archive.cancelRequests();super.onCleared()}

}
