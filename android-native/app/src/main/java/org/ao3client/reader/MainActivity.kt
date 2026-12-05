@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package org.ao3client.reader
import androidx.compose.foundation.background

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException

class MainActivity : ComponentActivity() {
    private val model: ClientState by viewModels()
    private fun readerVolumeDirection(keyCode:Int):Int? {
        if(model.screen!="reader" || !model.volumeNavigation || model.readerOverlayOpen)return null
        return when(keyCode){android.view.KeyEvent.KEYCODE_VOLUME_DOWN->model.volumeStep(true);android.view.KeyEvent.KEYCODE_VOLUME_UP->model.volumeStep(false);else->null}
    }
    override fun onKeyDown(keyCode:Int,event:android.view.KeyEvent):Boolean {
        val direction=readerVolumeDirection(keyCode)
        if(direction!=null){if(event.repeatCount==0)model.stepReading(direction);return true}
        return super.onKeyDown(keyCode,event)
    }
    override fun onKeyUp(keyCode:Int,event:android.view.KeyEvent):Boolean {
        if(readerVolumeDirection(keyCode)!=null)return true
        return super.onKeyUp(keyCode,event)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); enableEdgeToEdge()
        if(intent.getBooleanExtra("openInbox",false) && model.username!=null)model.showArchiveList("inbox")
        setContent {
            val colors = when(if(model.preferences.theme=="system") { if(isSystemInDarkTheme()) "dark" else "light" } else model.preferences.theme) {
                "dark" -> darkColorScheme(primary = Color(0xFFFFB3B9), background = Color(0xFF191B1E), surface = Color(0xFF191B1E))
                "sepia" -> lightColorScheme(primary = Color(0xFF843D21), background = Color(0xFFF1E3C7), surface = Color(0xFFF1E3C7))
                else -> lightColorScheme(primary = Color(0xFF920B19), secondary = Color(0xFF76564C), background = Color(0xFFFFF8F5), surface = Color(0xFFFFF8F5))
            }
            val readingFamily=readerFontFamily(model)
            val interfaceFamily=if(useImportedInterfaceFont(model.preferences))readingFamily else FontFamily.Default
            val typography=remember(interfaceFamily) {interfaceTypography(interfaceFamily)}
            val skin=if(model.accessibility.highContrast)accessibleSkin(model.appSkin,(model.appSkin?.colorScheme()?.background ?: colors.background).let{it.luminance()<.5f}) else model.appSkin
            val density=androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(LocalSkinTypography provides typography, LocalAppSkin provides skin, LocalSkinRadius provides skin?.takeIf{it.version>=2}?.cornerRadius, androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density.density*(skin?.uiScale ?: 1.0).toFloat(),density.fontScale)) {
                MaterialTheme(colorScheme = skin?.colorScheme() ?: colors,typography=typography,shapes=skin?.takeIf{it.version>=2}?.shapes() ?: Shapes()) {
                    ClientApp(model)
                }
            }
        }
    }
    override fun onStart(){super.onStart();InboxAlerts.foreground=true;InboxAlerts.schedule(this);model.startInboxChecks()}
    override fun onNewIntent(intent:android.content.Intent){super.onNewIntent(intent);setIntent(intent);if(intent.getBooleanExtra("openInbox",false) && model.username!=null)model.showArchiveList("inbox")}
    override fun onStop() {
        model.stopInboxChecks();InboxAlerts.foreground=false;InboxAlerts.schedule(this);
        model.flushDrafts();model.saveProgress(); super.onStop() }
}

@Composable fun ClientApp(vm: ClientState) {
    WritingReplaceDialog(vm)
    vm.pendingAccountForm?.let{pending->AlertDialog(onDismissRequest={vm.pendingAccountForm=null},title={Text("Discard changes?")},text={Text("Discard your unsaved changes and load this form from AO3?")},confirmButton={SkinTextButton(onClick={vm.pendingAccountForm=null;vm.showAccountEditor(pending.first,pending.second,pending.third,true)}){ActionLabel("Discard")}},dismissButton={SkinTextButton(onClick={vm.pendingAccountForm=null}){ActionLabel("Cancel")}})}
    if(vm.notice!=null) AlertDialog(onDismissRequest={vm.notice=null},title={Text("AO3 Client")},text={Text(vm.notice.orEmpty())},confirmButton={SkinTextButton(onClick={vm.notice=null}) { ActionLabel("OK") }})
    if(vm.settingsConfirmation) AlertDialog(
        onDismissRequest = { vm.settingsConfirmation = false },
        title = { Text("Settings saved") },
        text = { Text("Language and translation settings saved.") },
        confirmButton = { SkinTextButton(onClick = { vm.settingsConfirmation = false }) { ActionLabel("OK") } }
    )
    val keyboard = LocalSoftwareKeyboardController.current
    BackHandler(vm.screen !in listOf("home", "reader")) {
        keyboard?.hide()
        if(vm.screen=="nativeTools"){vm.toolsBack();return@BackHandler}
        vm.navigate(when (vm.screen) { "nativeTools"->vm.toolReturn; "accountForm"->vm.accountFormReturn; "skins" -> vm.skinReturn; "settings" -> vm.settingsReturn; "archiveBookmark" -> vm.bookmarkReturn; "archiveList" -> vm.archiveReturn; "series" -> vm.seriesReturn; "comments" -> vm.commentsReturn; "filters" -> "search"; "details" -> vm.detailsReturn; "profile" -> vm.profileReturn; "help" -> "home"; else -> "home" })
    }
    if(vm.screen=="website") {key(vm.websiteRevision) {ArchiveWebsiteScreen(vm)};return}
    if (vm.screen == "reader") { key(vm.selected?.id, vm.chapter, vm.readerRevision) { ReaderScreen(vm) }; return }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    SkinImageCanvas("window",Modifier.matchParentSize())
    Scaffold(containerColor=Color.Transparent,contentColor=MaterialTheme.colorScheme.onBackground,
        topBar = { if(vm.screen!="writing" || vm.writingId==null)ClientTopBar(vm) },
        bottomBar = { ClientBottomArea(vm) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            vm.error?.let { ErrorCard(it) { vm.error = null } }
            when(vm.screen) {
                "home" -> HomeScreen(vm)
                "help" -> HelpScreen(vm)
                "search" -> SearchScreen(vm)
                "library" -> LibraryScreen(vm)
                "writing" -> WritingScreen(vm)
                "news" -> NewsScreen(vm)
                "archiveBookmark" -> ArchiveBookmarkScreen(vm)
                "comments" -> CommentsScreen(vm)
                "archiveList" -> ArchiveListScreen(vm)
                "nativeTools" -> NativeToolsScreen(vm)
                "accountForm" -> AccountFormScreen(vm)
                "series" -> SeriesScreen(vm)
                "profile" -> ProfileScreen(vm)
                "filters" -> FilterScreen(vm)
                "details" -> DetailScreen(vm)
                "skins" -> SkinControls(vm)
                "settings" -> SettingsScreen(vm)
                "login" -> LoginScreen(vm)
                "account" -> Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)){ProfilePicture(vm,vm.username.orEmpty(),size=64.dp); Text(vm.username.orEmpty(),Modifier.weight(1f),style = MaterialTheme.typography.titleLarge)}; LocalProfilePictureControls(vm); MenuRow("View my profile",onClick={vm.showProfile("/users/"+vm.username.orEmpty())}); MenuRow("Browse my works",onClick=vm::myWorks); MenuRow("Marked for Later",onClick={vm.showAccountReadings(true)}); MenuRow("AO3 reading history",onClick={vm.showArchiveList("history")}); NativeAccountLinks(vm); Ao3AccountLinks(vm); HorizontalDivider(); SkinOutlinedButton(onClick=vm::verifyNativeSession,modifier=Modifier.fillMaxWidth()){ActionLabel("Check native sign-in")}; SkinOutlinedButton(onClick = vm::logout,modifier=Modifier.fillMaxWidth()) { ActionLabel("Sign out") } }
            }
        }
    }
}
}
@Composable internal fun ClientBottomArea(vm:ClientState,navigationInsets:WindowInsets=WindowInsets.navigationBars) {
    val mainScreen=vm.screen in listOf("home","search","library","writing","news","settings") && !(vm.screen=="writing" && vm.writingId!=null)
    Column(if(mainScreen)Modifier else Modifier.windowInsetsPadding(navigationInsets)) {
            RequestStatus(vm.loading,vm::cancelLoad)
            if (mainScreen) BoxWithConstraints {
            val density=androidx.compose.ui.platform.LocalDensity.current
            val lines=if(density.fontScale>=1.5f)2 else 1
            val labelHeight=with(density){(MaterialTheme.typography.labelMedium.lineHeight*lines).toDp()}
            val labelWidth=(maxWidth/5).coerceAtLeast(32.dp)
            val navLabel:@Composable (String)->Unit={value->Text(value,Modifier.requiredWidth(labelWidth).heightIn(min=labelHeight),maxLines=lines,overflow=TextOverflow.Ellipsis,textAlign=androidx.compose.ui.text.style.TextAlign.Center)}
            NavigationBar(modifier=Modifier.heightIn(min=maxOf(80.dp,48.dp+labelHeight))) {
            NavigationBarItem(selected = vm.screen == "home", onClick = { vm.navigate("home") }, icon = { Icon(Icons.Default.Home, null) }, label = { navLabel("Home") })
            NavigationBarItem(selected = vm.screen == "search" && !vm.ownWorks, onClick = { vm.ownWorks = false; vm.navigate("search") }, icon = { Icon(Icons.Default.Search, null) }, label = { navLabel("Search") })
            NavigationBarItem(selected = vm.screen == "library", onClick = { vm.navigate("library") }, icon = { Icon(ActionIcons.books, null) }, label = { navLabel("Library") })
            NavigationBarItem(selected = vm.screen == "writing",onClick={vm.openWriting()},icon={Icon(ActionIcons.draft,null)},label={navLabel("Writing")})
            NavigationBarItem(selected = vm.screen == "news",onClick={vm.navigate("news")},icon={Icon(ActionIcons.news,null)},label={navLabel("News")})
        } }
    }
}
@Composable internal fun RequestStatus(loading:Boolean,onCancel:()->Unit,modifier:Modifier=Modifier) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(loading) { visible=false;if(loading){kotlinx.coroutines.delay(500);visible=true} }
    if(loading && visible) Surface(color=MaterialTheme.colorScheme.surfaceContainer,modifier=modifier.fillMaxWidth()) {
        Row(Modifier.padding(start=16.dp,end=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            CircularProgressIndicator(Modifier.size(20.dp),strokeWidth=2.dp)
            Text("Loading…",Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium)
            IconButton(onClick=onCancel){Icon(Icons.Default.Close,"Cancel request")}
        }
    }
}
@Composable private fun ClientTopBar(vm: ClientState) {
    val showBack=vm.screen in listOf("nativeTools","accountForm","skins","archiveBookmark","comments","filters","details","login","profile","series","archiveList","help","account") || vm.screen=="settings" && vm.settingsReturn=="reader"
    val navigation: @Composable () -> Unit = {
        if(showBack)IconButton(onClick={if(vm.screen=="nativeTools")vm.toolsBack() else vm.navigate(when(vm.screen) {
            "nativeTools" -> vm.toolReturn; "accountForm" -> vm.accountFormReturn; "skins" -> vm.skinReturn; "settings" -> vm.settingsReturn; "archiveBookmark" -> vm.bookmarkReturn
            "archiveList" -> vm.archiveReturn; "series" -> vm.seriesReturn; "comments" -> vm.commentsReturn; "profile" -> vm.profileReturn; "login" -> "home"; "help" -> "home"; "account" -> "home"; "details" -> vm.detailsReturn; else -> "search"
        })}) {Icon(Icons.AutoMirrored.Filled.ArrowBack,"Back")}
    }
    val account: @Composable () -> Unit = {
        if(vm.screen!="login"){val context=LocalContext.current;var inboxMenu by remember{mutableStateOf(false)};Box{IconButton(onClick={inboxMenu=true}){BadgedBox(badge={vm.inboxUnread?.takeIf{it>0}?.let{Badge{Text(if(it>99)"99+" else "$it")}}}){Icon(ActionIcons.inbox,"Inbox and mail"+vm.inboxUnread?.let{" · $it unread"}.orEmpty())}};DropdownMenu(inboxMenu,{inboxMenu=false}){if(vm.username!=null)ActionDropdownItem("AO3 inbox",onClick={inboxMenu=false;vm.showArchiveList("inbox")});ActionDropdownItem("Mail",onClick={inboxMenu=false;openMail(context)});ActionDropdownItem("Open mail app",onClick={inboxMenu=false;externalMail(context)})}}}
        if(vm.screen !in listOf("login","settings")) {
            val user=vm.username
            if(user==null)SkinTextButton(onClick={vm.navigate("login")}) {ActionLabel("Sign in")}
            else {
                var expanded by remember(user) { mutableStateOf(false) }
                Box {
                    IconButton(onClick={expanded=true},modifier=Modifier.semantics { contentDescription="Account: $user" }) { ProfilePicture(vm,user,size=36.dp) }
                    DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) {
                        Text(user,Modifier.padding(horizontal=16.dp,vertical=8.dp),style=MaterialTheme.typography.titleMedium)
                        ActionDropdownItem("Settings",onClick={expanded=false;vm.navigate("settings")})
                        ActionDropdownItem("Check native sign-in",onClick={expanded=false;vm.verifyNativeSession()})
                        ActionDropdownItem("Account details",onClick={expanded=false;vm.navigate("account")})
                        ActionDropdownItem("My profile",onClick={expanded=false;vm.showProfile("/users/$user")})
                        listOf("bookmarks" to "My AO3 bookmarks","subscriptions" to "Subscriptions","inbox" to "Inbox").forEach{(kind,title)->ActionDropdownItem(title,onClick={expanded=false;vm.showArchiveList(kind)})}
                        ActionDropdownItem("Marked for Later",onClick={expanded=false;vm.showAccountReadings(true)})
                        ActionDropdownItem("AO3 reading history",onClick={expanded=false;vm.showArchiveList("history")})
                        ActionDropdownItem("My works",onClick={expanded=false;vm.myWorks()})
                        ActionDropdownItem("Sign out",onClick={expanded=false;vm.logout()})
                    }
                }
            }
        }
    }
    SkinHeader {
    if(vm.screen in listOf("home","search","library","writing","news","settings")) {
        Surface(color=Color.Transparent) {
            Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top+WindowInsetsSides.Horizontal)).heightIn(min=64.dp).padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                navigation()
                androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.icon),contentDescription=null,modifier=Modifier.size(width=44.dp,height=36.dp))
                Text("Archive of Our Own",Modifier.weight(1f),maxLines=2,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
                account()
            }
        }
    } else TopAppBar(title={Text(when(vm.screen) {
        "account" -> "Account"; "help" -> "AO3 help"; "nativeTools" -> vm.toolPage?.title ?: "AO3 tools"; "accountForm" -> vm.accountForm?.title ?: "AO3 account"; "skins" -> "App skin"; "archiveBookmark" -> "AO3 bookmark"; "comments" -> "Comments"; "filters" -> "Search filters"
        "archiveList" -> vm.archiveList?.title.orEmpty(); "series" -> "Series"; "details" -> "About this fic"; "login" -> "Sign in"; "profile" -> vm.profileUser; else -> "Archive of Our Own"
    },maxLines=1,overflow=TextOverflow.Ellipsis)},navigationIcon=navigation,actions={account()},colors=TopAppBarDefaults.topAppBarColors(containerColor=Color.Transparent,scrolledContainerColor=Color.Transparent))
    }
}

@Composable fun ErrorCard(message: String, dismiss: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            SelectionContainer(Modifier.weight(1f)) { Text(message, color = MaterialTheme.colorScheme.onErrorContainer) }
            IconButton(onClick = dismiss) { Icon(Icons.Default.Close, "Dismiss error") }
        }
    }
}
@Composable internal fun WorkCardHeader(vm:ClientState,entry:LibraryEntry,style:androidx.compose.ui.text.TextStyle){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.Top,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        Text(entry.fic.title,Modifier.weight(1f),style=style)
        IconToggleButton(checked=entry.favorite,onCheckedChange={vm.favorite(entry.fic.id,it)},modifier=Modifier.size(48.dp).semantics{contentDescription=if(entry.favorite)"Remove local favorite" else "Add local favorite";stateDescription=if(entry.favorite)"Favorited locally" else "Not favorited"}){Icon(if(entry.favorite)Icons.Default.Favorite else Icons.Default.FavoriteBorder,null)}
    }
}
@Composable fun HomeScreen(vm:ClientState) {
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        item {Text("Home",style=MaterialTheme.typography.headlineMedium)}
        item {Text("${vm.libraryEntries.size} recent works · ${vm.libraryEntries.count{it.offline}} offline · ${vm.libraryEntries.count{it.favorite}} favorites")}
        item {FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){SkinButton(onClick={vm.navigate("search")}){ActionLabel("Search")};SkinOutlinedButton(onClick={vm.refreshLibrary();vm.navigate("library")}){ActionLabel("Library")};SkinOutlinedButton(onClick=vm::showSkins){ActionLabel("App skin")};SkinOutlinedButton(onClick={vm.navigate("settings")}){ActionLabel("Settings")}}}
        if(vm.followingUpdates.isNotEmpty()){
            item{Text("Following updates",style=MaterialTheme.typography.titleLarge)}
            items(vm.followingUpdates.take(5),key={"feed:"+it.target}){update->MenuRow(update.title,supportingText=update.updated,icon=ActionIcons.feed,onClick={vm.openArchiveEntry(update.target)})}
        }
        item {Text("Recent reads",style=MaterialTheme.typography.titleLarge)}
        if(vm.libraryEntries.isEmpty())item{Text("No recent reads.")}
        items(vm.libraryEntries.take(5),key={it.fic.id}) {entry->SkinCard(onClick={vm.openLibrary(entry)},modifier=Modifier.fillMaxWidth(),header={WorkCardHeader(vm,entry,MaterialTheme.typography.titleMedium)}){Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text("by ${entry.fic.author}");Text(if(entry.offline)"Available offline" else "Online",style=MaterialTheme.typography.labelMedium)}}}
        item {SkinOutlinedButton(onClick={vm.navigate("help")},modifier=Modifier.fillMaxWidth()){ActionLabel("AO3 help")}}
        item {SkinOutlinedButton(onClick={vm.openWebsite(Archive.BASE+"/")},modifier=Modifier.fillMaxWidth()){ActionLabel("Browse AO3 website")}}
    }
}
@Composable private fun HelpScreen(vm:ClientState) {
    val context=LocalContext.current
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        items(listOf("Help and FAQs" to "/faq","News" to "/admin_posts","News feed" to "/admin_posts.rss","Known issues" to "/known_issues","Contact Support" to "/support","Report abuse" to "/abuse_reports/new","Terms of Service" to "/tos","Content policy" to "/content","AO3 privacy policy" to "/privacy")) { (title,path) ->
            MenuRow(title,onClick={vm.showTools(path)})
        }
        item { MenuRow("Donate to OTW",icon=ActionIcons.forLabel("Favorites"),onClick={context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse("https://donate.transformativeworks.org/")))}) }
    }
}
@Composable fun SearchScreen(vm: ClientState) {
    val keyboard=LocalSoftwareKeyboardController.current
    val listState=rememberLazyListState()
    val result=vm.listing
    LazyColumn(state=listState,modifier=Modifier.fillMaxSize(),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        if(!vm.ownWorks) {
            item {FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                listOf("people" to "People","tags" to "Tags","bookmarks" to "Bookmarks").forEach{(kind,title)->SkinTextButton(onClick={vm.startDiscovery(kind)}){ActionLabel(title)}}
                SkinTextButton(onClick={vm.showArchiveList("media")}){ActionLabel("Fandoms")}
                SkinTextButton(onClick={vm.showTools("/collections")}){ActionLabel("Collections")}
            }}
            item {Row(verticalAlignment=Alignment.CenterVertically) {
                SkinOutlinedTextField(vm.query,{vm.query=it},Modifier.weight(1f),placeholder={Text("Title, author, keywords")},singleLine=true,
                    keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),keyboardActions=KeyboardActions(onSearch={keyboard?.hide();vm.search()}))
                IconButton(onClick={keyboard?.hide();vm.search()},enabled=!vm.loading){Icon(Icons.Default.Search,"Search AO3")}
            }}
            item {Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                Text("Search",Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
                FilterChip(leadingIcon={Icon(ActionIcons.filter,null,Modifier.size(18.dp))},selected=vm.filters.isNotEmpty(),onClick={keyboard?.hide();vm.navigate("filters")},label={Text("Filters${if(vm.filters.isEmpty()) "" else " · ${vm.filters.size}"}")})
            }}
        } else item {Text(vm.accountListTitle,style=MaterialTheme.typography.headlineSmall)}
        if(result==null)item{Text(if(vm.ownWorks)if(vm.loading)"Loading account list…" else "Account list unavailable." else "Enter a search.",Modifier.padding(24.dp))}
        else {
            if (result.total.isNotBlank()) item { Text(result.total, style = MaterialTheme.typography.labelLarge) }
            if (result.works.isEmpty() && result.unavailable.isEmpty()) item { Text(if(vm.ownWorks) "No works in this list." else "No works found.") }
            items(result.works, key = { it.id }) { fic ->
                SkinCard(onClick = { vm.showDetails(fic) }, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(fic.title.ifBlank { "Untitled" }, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        Text("by ${fic.author}", style = MaterialTheme.typography.bodyMedium)
                        if (fic.fandom.isNotBlank()) Text(fic.fandom, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (fic.summary.isNotBlank()) Text(fic.summary, maxLines = 4, overflow = TextOverflow.Ellipsis)
                        if (fic.stats.isNotBlank()) Text(fic.stats, style = MaterialTheme.typography.bodySmall)
                        if(fic.readingInfo.isNotBlank())Text(fic.readingInfo,style=MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            items(result.unavailable) { info -> Text(info,Modifier.padding(vertical=12.dp)) }
            if(result.pages > 1) item {
                PageNavigation(result.page,result.pages,!vm.loading,{vm.search(result.page-1,false)},{vm.search(result.page+1,false)})
            }

        }
    }
    LaunchedEffect(result?.page,result?.works?.firstOrNull()?.id){listState.scrollToItem(0)}
}
@Composable fun FilterScreen(vm: ClientState) {
    val draft = vm.filterDraft
    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            items(Catalogue.fields, key = { it.key }) { field -> FilterControl(field, draft[field.key].orEmpty(), { values -> vm.filterDraft = if(values.isEmpty()) vm.filterDraft - field.key else vm.filterDraft + (field.key to values) }, vm) }
        }
        Surface(tonalElevation = 3.dp) {
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SkinOutlinedButton(onClick = { vm.filterDraft = emptyMap() }) { ActionLabel("Reset") }
                SkinButton(onClick = { vm.filters = vm.filterDraft; vm.search() }, Modifier.weight(1f)) { ActionLabel("Apply and search") }
            }
        }
    }
}
@Composable fun FilterControl(field: FilterField, values: List<String>, update: (List<String>) -> Unit, vm: ClientState) {
    var expanded by rememberSaveable(field.key) { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    var requestSuggestions by remember { mutableStateOf(false) }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    val value = values.firstOrNull().orEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if(field.choices.isNotEmpty()) {
            MenuRow(
                title = field.label,
                supportingText = if(values.isEmpty()) "Any" else field.choices.filter { it.value in values }.joinToString { it.label },
                onClick = { expanded = !expanded },
                trailing = { Icon(if(expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,if(expanded) "Collapse" else "Expand") }
            )
            if(expanded) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = values.isEmpty(), onClick = { update(emptyList()) }, label = { Text("Any") })
                    field.choices.forEach { choice -> FilterChip(selected = choice.value in values, onClick = { update(if(field.multi) if(choice.value in values) values - choice.value else values + choice.value else if(choice.value in values) emptyList() else listOf(choice.value)) }, label = { Text(choice.label) }) }
                }
            }
        } else {
            var input by remember(field.key) { mutableStateOf(TextFieldValue(value)) }
            LaunchedEffect(value) { if(input.text != value) input = TextFieldValue(value, TextRange(value.length)) }
            SkinOutlinedTextField(input, { requestSuggestions = true; input = it; update(if(it.text.isBlank()) emptyList() else listOf(it.text)) }, Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }, label = { Text(field.label) }, placeholder = { Text(field.hint) }, singleLine = true)
            val term = activeTagToken(value, input.selection.end).term
            LaunchedEffect(value, input.selection.end, focused, requestSuggestions) {
                suggestions = emptyList()
                if (field.suggestion != null && term.length >= 2 && focused && requestSuggestions) {
                    delay(300)
                    try { suggestions = vm.suggestions(field.suggestion, term) } catch(e: CancellationException) { throw e } catch (_: Exception) { suggestions = emptyList() }
                }
            }
            if(suggestions.isNotEmpty()) Surface(shape = RoundedCornerShape(8.dp), tonalElevation = 3.dp) {
                Column(Modifier.padding(vertical = 4.dp)) { suggestions.forEach { tag -> MenuRow(title = tag, onClick = {
                    val replacement = insertTag(value, input.selection.end, tag)
                    requestSuggestions = false
                    input = TextFieldValue(replacement.text, TextRange(replacement.cursor))
                    suggestions = emptyList(); update(listOf(replacement.text))
                }) } }
            }
        }
    }
}
@Composable fun DetailScreen(vm: ClientState) {
    val fic = vm.selected ?: return
    var downloadUrl by rememberSaveable { mutableStateOf("") }
    var downloadWorkId by rememberSaveable { mutableStateOf("") }
    var downloadFormat by rememberSaveable { mutableStateOf("") }
    val saveDownload=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if(uri!=null) vm.saveOfficialDownload(downloadWorkId,OfficialDownload(downloadFormat,downloadUrl),uri)
    }
    vm.officialDownloads?.let { formats -> AlertDialog(onDismissRequest={vm.officialDownloads=null},title={Text("Download")},text={
        Column { if(formats.isEmpty()) Text("AO3 has no download formats available for this work.")
            formats.forEach { item -> SkinTextButton(onClick={downloadWorkId=fic.id;downloadUrl=item.url;downloadFormat=item.format;vm.officialDownloads=null;saveDownload.launch(item.filename)}) { ActionLabel(item.format.uppercase(),ActionIcons.download) } }
        }
    },confirmButton={SkinTextButton(onClick={vm.officialDownloads=null}) { ActionLabel("Close") }}) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(fic.title, style = MaterialTheme.typography.headlineMedium)
        Text("by ${fic.author}",modifier=if(fic.authorPath.isNotBlank())Modifier.clickable(role=androidx.compose.ui.semantics.Role.Button){vm.showProfile(fic.authorPath)} else Modifier,style=MaterialTheme.typography.titleMedium,color=if(fic.authorPath.isNotBlank())MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,textDecoration=if(fic.authorPath.isNotBlank())androidx.compose.ui.text.style.TextDecoration.Underline else null)
        SkinButton(onClick=vm::read,enabled=!vm.loading,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){ActionLabel(if(vm.loading)"Loading fic…" else "Read fic")}
        HorizontalDivider()
        if(fic.rating.isNotBlank()) Text("Rating · ${fic.rating}")
        if(fic.warnings.isNotBlank()) Text("Warnings · ${fic.warnings}")
        if(fic.fandom.isNotBlank()) Text(fic.fandom, color = MaterialTheme.colorScheme.primary)
        if(fic.stats.isNotBlank()) Text(fic.stats, style = MaterialTheme.typography.bodyMedium)
        if(fic.summary.isNotBlank()) { Text("Summary", style = MaterialTheme.typography.titleMedium); SelectionContainer { Text(fic.summary) } }
        if(fic.tags.isNotBlank()) { Text("Tags", style = MaterialTheme.typography.titleMedium); Text(fic.tags) }
        HorizontalDivider()
        FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){KudosButton(vm,fic.id);WorkAccountButton(vm,fic.id)}
        MenuRow("Series",onClick={vm.showSeries()},enabled=!vm.loading)
        MenuRow("Comments",onClick={vm.showComments(fic.id)})
        LocalWorkBookmarkButton(vm,fic,menu=true)
        MenuRow("Download",onClick={vm.fetchOfficialDownloads(fic.id)},enabled=!vm.loading)
        Ao3WorkLinks(vm,fic.id)

    }
}
@Composable fun LoginScreen(vm: ClientState) {
    var name by rememberSaveable { mutableStateOf("") }; var password by remember { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text("Sign in to AO3", style = MaterialTheme.typography.headlineMedium)
        SkinOutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Username or email") }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
        SkinOutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Password") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { keyboard?.hide(); vm.login(name, password); password = "" }))
        SkinButton(onClick = { keyboard?.hide(); vm.login(name, password); password = "" }, enabled = name.isNotBlank() && password.isNotEmpty() && !vm.loading, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { ActionLabel("Sign in") }
        SkinOutlinedButton(onClick={keyboard?.hide();password="";vm.openWebsite(Archive.BASE+"/users/login")},modifier=Modifier.fillMaxWidth()) {ActionLabel("Sign in on AO3 website")}
    }
}
@Composable fun ReadingAppearanceControls(vm: ClientState) {
    val prefs = vm.preferences
    Text("Reading appearance", style = MaterialTheme.typography.titleLarge)
    SkinOutlinedButton(onClick=vm::showSkins){ActionLabel("App skin" + (vm.appSkin?.let { " · "+it.name } ?: ""))}
    if(vm.appSkin!=null)LabeledSwitch("Use app skin colors for reading",prefs.useAppSkinColors,{vm.appearance(useAppSkinColors=it)})
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("system" to "System", "light" to "Light", "sepia" to "Sepia", "dark" to "Dark").forEach { (value, title) ->
            FilterChip(leadingIcon={Icon(ActionIcons.forLabel(title)!!,null,Modifier.size(18.dp))},selected = (vm.appSkin == null || !prefs.useAppSkinColors) && prefs.theme == value, onClick = { vm.appearance(theme = value,useAppSkinColors=false) }, label = { Text(title) })
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("serif" to "Serif", "sans-serif" to "Sans serif").forEach { (value, title) ->
            FilterChip(selected = prefs.fontFamily == value, onClick = { vm.appearance(family = value) }, label = { Text(title) })
        }
    }
    FontControls(vm)
    Text("Text size · ${prefs.fontSize}")
    Slider(value = prefs.fontSize.toFloat(), onValueChange = { vm.fontSize(it.toInt()) }, valueRange = 14f..32f, steps = 17)
    Text("Line spacing · ${"%.1f".format(prefs.lineSpacing)}")
    Slider(value = prefs.lineSpacing, onValueChange = { vm.appearance(spacing = it) }, valueRange = 1.2f..2.2f, steps = 9)
    Text("Side margins · ${prefs.margin}")
    Slider(value=prefs.margin.toFloat(),onValueChange={vm.appearance(margin=it.toInt())},valueRange=0f..64f,steps=15)
    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        listOf("left" to "Left","justify" to "Justified","center" to "Center","right" to "Right").forEach { (value,title) ->
            FilterChip(selected=prefs.alignment==value,onClick={vm.appearance(alignment=value)},leadingIcon={Icon(ActionIcons.forLabel(title)!!,null,Modifier.size(18.dp))},label={Text(title)})
        }
    }
    val previewColors=readerColors(vm)
    Text("Sample text.\n\nSecond paragraph.",modifier=Modifier.fillMaxWidth().border(1.dp,MaterialTheme.colorScheme.outline,RoundedCornerShape(8.dp)).background(previewColors.background,RoundedCornerShape(8.dp)).padding(horizontal=prefs.margin.dp,vertical=12.dp),color=previewColors.onBackground,textAlign=readingAlignment(prefs.alignment),
        fontFamily = readerFontFamily(vm),
        fontSize = prefs.fontSize.sp, lineHeight = (prefs.fontSize * prefs.lineSpacing).sp)
    AccessibilityControls(vm)
}

@Composable fun SettingsScreen(vm: ClientState) {
    val context=LocalContext.current
    val notificationPermission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->vm.inboxAlerts(granted)}
    var language by rememberSaveable { mutableStateOf(vm.preferences.language) }
    var filter by rememberSaveable { mutableStateOf(vm.preferences.filterLanguage) }
    var service by rememberSaveable { mutableStateOf(vm.preferences.service) }
    var apiKey by rememberSaveable { mutableStateOf(vm.preferences.apiKey) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        LocalProfilePictureControls(vm)
        LabeledSwitch("Inbox notifications",vm.inboxAlerts,{enabled->if(enabled && android.os.Build.VERSION.SDK_INT>=33 && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS) else vm.inboxAlerts(enabled)})
        if(vm.inboxAlerts)Text("Every 30 minutes",style=MaterialTheme.typography.bodySmall)
        ReadingAppearanceControls(vm)
        HorizontalDivider()
        LibraryBackupControls(vm)
        StorageControls(vm)
        AboutControls()
        HorizontalDivider()
        Text("Language", style = MaterialTheme.typography.titleLarge)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Default language code", style = MaterialTheme.typography.labelLarge)
            SkinOutlinedTextField(language, { language = it }, Modifier.fillMaxWidth().semantics { contentDescription = "Default language code" }, singleLine = true)
        }
        LabeledCheckbox("Use this language for new searches",filter,{filter=it})
        HorizontalDivider(); Text("Translation service", style = MaterialTheme.typography.titleLarge)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("LibreTranslate URL", style = MaterialTheme.typography.labelLarge)
            SkinOutlinedTextField(service, { service = it }, Modifier.fillMaxWidth().semantics { contentDescription = "LibreTranslate URL" }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), singleLine = true)
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("API key (optional)", style = MaterialTheme.typography.labelLarge)
            SkinOutlinedTextField(apiKey, { apiKey = it }, Modifier.fillMaxWidth().semantics { contentDescription = "API key (optional)" }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
        }
        SkinButton(onClick = { vm.savePreferences(vm.preferences.copy(language = language, filterLanguage = filter, service = service, apiKey = apiKey)) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { ActionLabel("Save language and translation") }
    }
}

@Composable fun LibraryBackupControls(vm: ClientState) {
    val resolver=LocalContext.current.applicationContext.contentResolver
    var includeDownloads by rememberSaveable { mutableStateOf(true) }
    var confirm by rememberSaveable { mutableStateOf<android.net.Uri?>(null) }
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> uri?.let { vm.exportLibrary({ resolver.openOutputStream(it) ?: error("Cannot create backup") },includeDownloads) } }
    val restore=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { confirm=it }
    Text("Library backup",style=MaterialTheme.typography.titleLarge)
    Text("Backups contain reading data, not credentials. Files are not encrypted.",style=MaterialTheme.typography.bodySmall)
    LabeledCheckbox("Include downloaded chapter text",includeDownloads,{includeDownloads=it})
    SkinOutlinedButton(onClick={export.launch("ao3-library-backup.json")},enabled=!vm.loading,modifier=Modifier.fillMaxWidth()) { ActionLabel("Export library backup") }
    SkinOutlinedButton(onClick={restore.launch(arrayOf("application/json","text/plain","application/octet-stream"))},enabled=!vm.loading,modifier=Modifier.fillMaxWidth()) { ActionLabel("Import library backup") }
    if(confirm!=null) AlertDialog(onDismissRequest={confirm=null},title={Text("Import library backup?")},text={Text("This adds the backup's fics and bookmarks. Existing downloads and progress are kept.")},confirmButton={SkinTextButton(onClick={ val uri=confirm; confirm=null; if(uri!=null)vm.importLibrary { resolver.openInputStream(uri) ?: error("Cannot read backup") } }) { ActionLabel("Import") }},dismissButton={SkinTextButton(onClick={confirm=null}) { ActionLabel("Cancel") }})
}

@Composable fun LibraryScreen(vm: ClientState) {
    var removeEntry by remember{mutableStateOf<LibraryEntry?>(null)}
    var filter by rememberSaveable { mutableStateOf("recent") }
    var query by rememberSaveable { mutableStateOf("") }
    val entries = vm.libraryEntries.filter { (filter != "offline" || it.offline) && (filter != "favorites" || it.favorite) && (filter != "bookmarks" || it.bookmarked) && (it.fic.title.contains(query, true) || it.fic.author.contains(query, true) || it.localTags.contains(query,true) || it.localNotes.contains(query,true)) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SkinOutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Search library") }, singleLine = true) }
        item { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("recent" to "Recent", "offline" to "Offline", "favorites" to "Favorites", "bookmarks" to "Bookmarks").forEach { (value, title) -> FilterChip(selected = filter == value, onClick = { filter = value }, leadingIcon={Icon(if(value=="bookmarks")ActionIcons.savedWork else ActionIcons.forLabel(title)!!,null,Modifier.size(18.dp))}, label = { Text(title) }) }
        } }
        if(entries.isEmpty()) item { Text("No works.") }
        items(entries, key = { it.fic.id }) { entry ->
            SkinCard(onClick = { vm.openLibrary(entry) }, modifier = Modifier.fillMaxWidth(),header={WorkCardHeader(vm,entry,MaterialTheme.typography.titleLarge)}) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {

                    Text("by ${entry.fic.author}")
                    if(entry.localTags.isNotBlank())Text(entry.localTags,style=MaterialTheme.typography.bodyMedium)
                    Text(if(entry.offline) "Available offline" else "Needs AO3 to reopen", style = MaterialTheme.typography.labelLarge)
                    if(entry.offline)Text("Saved · "+(if(entry.savedAt>0)java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM,java.text.DateFormat.SHORT).format(java.util.Date(entry.savedAt)) else "Date unavailable")+" · "+android.text.format.Formatter.formatShortFileSize(LocalContext.current,entry.savedBytes),style=MaterialTheme.typography.bodySmall)
                    Text("Last read · " + java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT).format(java.util.Date(entry.openedAt)), style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LocalWorkBookmarkButton(vm,entry.fic)
                        if(entry.offline){
                            SkinTextButton(onClick={vm.updateOffline(entry)},enabled=!vm.loading){Icon(Icons.Default.Refresh,null);Spacer(Modifier.width(6.dp));Text("Update offline copy")}
                            SkinTextButton(onClick={removeEntry=entry},enabled=!vm.loading){ActionLabel("Remove download")}
                        }
                    }
                }
            }
        }
    }
    removeEntry?.let{entry->AlertDialog(onDismissRequest={removeEntry=null},title={Text("Remove offline copy?")},text={Text("Remove the saved text for “${entry.fic.title}”? Favorites, bookmarks and reading position are kept.")},confirmButton={SkinTextButton(onClick={removeEntry=null;vm.removeOffline(entry.fic.id)}){ActionLabel("Remove")}},dismissButton={SkinTextButton(onClick={removeEntry=null}){ActionLabel("Cancel")}})}

}

@Composable fun ProfileScreen(vm: ClientState) {
    Column(Modifier.fillMaxSize()) {
        FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = vm.profileTab == "profile", onClick = { vm.profileTab = "profile" }, label = { Text("Profile") })
            FilterChip(selected = vm.profileTab == "works", onClick = { vm.profileWorks(false) }, label = { Text("Works") })
            FilterChip(selected = vm.profileTab == "bookmarks", onClick = { vm.profileWorks(true) }, label = { Text("Public fic bookmarks") })
        }
        if(vm.profileTab == "profile") {
            val profile = vm.profile
            LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                item { Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)){ProfilePicture(vm,vm.profileUser,profile?.avatarUrl.orEmpty(),profile?.avatarAlt.orEmpty());Text(vm.profileUser,Modifier.weight(1f),style=MaterialTheme.typography.headlineMedium)} }
                item{EntitySubscriptionButton(vm,"User",vm.profileUser)}
                if(vm.username!=null)item{FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){if(vm.username==vm.profileUser){SkinTextButton(onClick={vm.showAccountEditor("profile")}){ActionLabel("Edit profile")};SkinTextButton(onClick={vm.showArchiveList("pseuds")}){ActionLabel("Pseuds")}}else{SkinOutlinedButton(onClick={vm.showAccountEditor("mute",vm.profileUser)}){ActionLabel("Mute")};SkinOutlinedButton(onClick={vm.showAccountEditor("block",vm.profileUser)}){ActionLabel("Block")}}}}
                if(profile != null) {
                    if(profile.title.isNotBlank()) item { Text(profile.title, style = MaterialTheme.typography.titleLarge) }
                    if(profile.details.isNotBlank()) item { Text(profile.details) }
                    item { Text("Biography", style = MaterialTheme.typography.titleMedium) }
                    val blocks=pageBlocks(profile.biographyHtml,"/users/${vm.profileUser}/profile")
                    if(blocks.isNotEmpty())items(blocks){block->if(block.kind=="image")PageImage(block,vm.loadContentImages,vm.accessibility)else PageText(block){path->vm.openArchiveEntry(path)}}
                    else item { SelectionContainer { Text(profile.biography.ifBlank { "No public biography provided." }) } }
                }
            }
        } else {
            val result = vm.profileListing
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if(result?.works?.isEmpty() == true) item { Text("No public fics in this view.") }
                items(result?.works.orEmpty(), key = { it.id }) { fic -> SkinCard(onClick = { vm.showDetails(fic) }, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Text(fic.title, style = MaterialTheme.typography.titleLarge); Text("by ${fic.author}"); if(fic.summary.isNotBlank()) Text(fic.summary, maxLines = 4, overflow = TextOverflow.Ellipsis); Text(fic.stats, style = MaterialTheme.typography.bodySmall) }
                } }
                if(result != null && result.pages > 1) item { PageNavigation(result.page,result.pages,!vm.loading,{vm.profileWorks(vm.profileTab=="bookmarks",result.page-1)},{vm.profileWorks(vm.profileTab=="bookmarks",result.page+1)}) }
            }
        }
    }
}

@Composable internal fun SeriesScreen(vm:ClientState) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        Text("Series",style=MaterialTheme.typography.headlineMedium)
        val entries=vm.workSeries
        if(entries!=null && entries.isEmpty())Text("This work is not part of a series.")
        entries?.forEach {entry->
            Text(entry.position,style=MaterialTheme.typography.titleMedium)
            SkinOutlinedButton(onClick={vm.showArchiveList("series",entry.id)}){ActionLabel("View series")}
            SkinButton(onClick={entry.previous?.let(vm::openSeriesWork)},enabled=entry.previous!=null && !vm.loading,modifier=Modifier.fillMaxWidth()){ActionLabel("Previous work")}
            SkinButton(onClick={entry.next?.let(vm::openSeriesWork)},enabled=entry.next!=null && !vm.loading,modifier=Modifier.fillMaxWidth()){ActionLabel("Next work")}
            HorizontalDivider()
        }
    }
}
