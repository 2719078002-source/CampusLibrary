from pathlib import Path
import matplotlib.pyplot as plt
from matplotlib.patches import Rectangle, FancyBboxPatch, Ellipse, Polygon, Circle
from PIL import Image, ImageDraw, ImageFont

ROOT = Path('/mnt/agents/output/app')
OUT = ROOT / 'diagrams'
OUT.mkdir(exist_ok=True)
INK = '#262626'; PAPER = '#fdfaf6'; ACCENT = '#f2e297'; MUTED = '#6f6c65'; RED = '#a53b2b'; GREEN = '#285f47'
plt.rcParams.update({'font.family': 'DejaVu Sans', 'text.color': INK, 'axes.edgecolor': INK})

def canvas(name, figsize=(12, 7)):
    fig, ax = plt.subplots(figsize=figsize, facecolor=PAPER)
    ax.set_xlim(0, 100); ax.set_ylim(0, 100); ax.axis('off'); ax.set_facecolor(PAPER)
    return fig, ax, OUT / name

def save(fig, path):
    fig.savefig(path, dpi=180, bbox_inches='tight', facecolor=PAPER, pad_inches=.18)
    plt.close(fig)

def title(ax, text, subtitle=None):
    ax.text(3, 96, text, fontsize=18, fontweight='bold', va='top')
    if subtitle: ax.text(3, 91, subtitle, fontsize=9, color=MUTED, va='top')
    ax.plot([3,97],[88,88],color=INK,lw=1)

def box(ax, x, y, w, h, text, fill=PAPER, size=10, rounded=False, lw=1.2):
    patch = FancyBboxPatch((x,y),w,h,boxstyle='round,pad=.4,rounding_size=1.2' if rounded else 'square,pad=0',facecolor=fill,edgecolor=INK,lw=lw)
    ax.add_patch(patch); ax.text(x+w/2,y+h/2,text,ha='center',va='center',fontsize=size,wrap=True)
    return patch

def arrow(ax, x1,y1,x2,y2,text=None, dashed=False, rad=0):
    ax.annotate('',xy=(x2,y2),xytext=(x1,y1),arrowprops=dict(arrowstyle='-|>',lw=1.15,color=INK,linestyle='--' if dashed else '-',connectionstyle=f'arc3,rad={rad}'))
    if text: ax.text((x1+x2)/2,(y1+y2)/2+1.5,text,ha='center',fontsize=8,backgroundcolor=PAPER,color=INK)

def actor(ax,x,y,label):
    ax.add_patch(Circle((x,y+7),1.8,fill=False,ec=INK,lw=1.2)); ax.plot([x,x],[y+5.2,y],c=INK,lw=1.2)
    ax.plot([x-3,x+3],[y+3.5,y+3.5],c=INK,lw=1.2); ax.plot([x,x-2.5],[y,y-4],c=INK,lw=1.2); ax.plot([x,x+2.5],[y,y-4],c=INK,lw=1.2)
    ax.text(x,y-7,label,ha='center',fontsize=10,fontweight='bold')

def use_case(name, heading, actor_specs, cases, associations):
    fig,ax,path=canvas(name); title(ax,heading,'UML use case notation · system boundary and actor responsibilities')
    ax.add_patch(Rectangle((24,5),72,80,fill=False,ec=INK,lw=1.2)); ax.text(26,82,'Campus Library Borrowing System',fontsize=10,fontweight='bold')
    positions={}
    for key,x,y,label in actor_specs: actor(ax,x,y,label); positions[key]=(x,y)
    for key,x,y,label,w in cases:
        e=Ellipse((x,y),w,9,facecolor=ACCENT if key in ('borrow','return','add','edit') else PAPER,edgecolor=INK,lw=1.1); ax.add_patch(e)
        ax.text(x,y,label,ha='center',va='center',fontsize=9); positions[key]=(x,y)
    for a,b in associations:
        x1,y1=positions[a]; x2,y2=positions[b]
        if a in ('student','admin'): x1=16 if x1<24 else x1
        ax.plot([x1,x2],[y1,y2],c=INK,lw=.85)
    save(fig,path)

use_case('01-top-level-use-case.png','Top-level Use Case Diagram',
 [('student',10,48,'Student'),('admin',10,25,'Administrator')],
 [('login',48,74,'Authenticate user',27),('catalogue',48,59,'Search and filter catalogue',31),('borrow',48,43,'Borrow / return books',27),('reserve',48,27,'Manage reservations',26),('administer',76,43,'Manage books and loans',30),('audit',76,25,'Review activity log',25)],
 [('student','login'),('student','catalogue'),('student','borrow'),('student','reserve'),('admin','login'),('admin','administer'),('admin','audit')])
use_case('02-student-sub-use-case.png','Student Sub-use Case Diagram',
 [('student',10,45,'Student')],
 [('login',48,75,'Sign in / sign out',25),('search',48,61,'Search by title, author or ISBN',33),('filter',77,61,'Filter discipline / availability',29),('borrow',43,43,'Borrow available copy',25),('return',72,43,'Record a return',23),('reserve',43,26,'Reserve unavailable title',27),('cancel',72,26,'Cancel waiting request',25)],
 [('student','login'),('student','search'),('student','filter'),('student','borrow'),('student','return'),('student','reserve'),('student','cancel')])
use_case('03-admin-sub-use-case.png','Administrator Sub-use Case Diagram',
 [('admin',10,45,'Administrator')],
 [('login',47,75,'Staff authentication',25),('monitor',47,60,'Monitor all loans',24),('return',76,60,'Record student return',26),('add',42,42,'Add catalogue record',25),('edit',70,42,'Edit details / copy totals',28),('stock',48,25,'Validate stock consistency',27),('audit',76,25,'Inspect audit trail',24)],
 [('admin','login'),('admin','monitor'),('admin','return'),('admin','add'),('admin','edit'),('admin','stock'),('admin','audit')])

def activity(name,heading,nodes,edges):
    fig,ax,path=canvas(name,(11,8)); title(ax,heading,'Activity flow · decision points and failure feedback')
    pos={}
    for n in nodes:
        key,x,y,label,kind=n; pos[key]=(x,y)
        if kind=='start': ax.add_patch(Circle((x,y),1.8,color=INK))
        elif kind=='end': ax.add_patch(Circle((x,y),2.1,fill=False,ec=INK,lw=1.4)); ax.add_patch(Circle((x,y),1.2,color=INK))
        elif kind=='decision':
            ax.add_patch(Polygon([(x,y+4.5),(x+8,y),(x,y-4.5),(x-8,y)],closed=True,facecolor=ACCENT,edgecolor=INK)); ax.text(x,y,label,ha='center',va='center',fontsize=8)
        else: box(ax,x-12,y-3.2,24,6.4,label,PAPER,8,rounded=True)
    for a,b,label in edges:
        x1,y1=pos[a];x2,y2=pos[b]; arrow(ax,x1,y1-3.5,x2,y2+3.5,label)
    save(fig,path)

activity('04-activity-authentication.png','Activity Diagram: Authentication',
 [('s',50,83,'','start'),('form',50,74,'Display login form','process'),('submit',50,64,'Submit username and password','process'),('valid',50,51,'Credentials valid?','decision'),('error',22,36,'Show access-denied message','process'),('session',50,35,'Create session and CSRF token','process'),('role',50,23,'Load role-specific dashboard','process'),('e',50,11,'','end')],
 [('s','form',''),('form','submit',''),('submit','valid',''),('valid','error','No'),('valid','session','Yes'),('session','role',''),('role','e','')])
activity('05-activity-borrowing.png','Activity Diagram: Borrowing',
 [('s',50,84,'','start'),('search',50,75,'Search catalogue and select title','process'),('available',50,62,'Available copy?','decision'),('reserve',18,47,'Offer reservation','process'),('confirm',50,47,'Confirm borrowing','process'),('duplicate',50,34,'Existing active loan?','decision'),('reject',20,20,'Reject with explanation','process'),('transaction',50,19,'Insert loan; decrement stock; write audit event','process'),('e',50,7,'','end')],
 [('s','search',''),('search','available',''),('available','reserve','No'),('available','confirm','Yes'),('confirm','duplicate',''),('duplicate','reject','Yes'),('duplicate','transaction','No'),('transaction','e','')])
activity('06-activity-return.png','Activity Diagram: Return and Reservation Cancellation',
 [('s',50,84,'','start'),('select',50,75,'Open register and select active record','process'),('valid',50,62,'Owner and status valid?','decision'),('error',20,46,'Reject request safely','process'),('confirm',50,46,'Confirm operation','process'),('return',50,32,'Mark returned / cancelled in transaction','process'),('stock',50,20,'Restore stock for a return; append audit event','process'),('e',50,8,'','end')],
 [('s','select',''),('select','valid',''),('valid','error','No'),('valid','confirm','Yes'),('confirm','return',''),('return','stock',''),('stock','e','')])

# Architecture
fig,ax,path=canvas('07-system-architecture.png'); title(ax,'System Architecture Diagram','Browser – Java web server – JDBC – MySQL-compatible database')
box(ax,5,48,23,25,'CLIENT\n\nChrome / Edge / mobile browser\nHTML · CSS · JavaScript\nHTTP forms + JSON health check',PAPER,10)
box(ax,38,40,27,40,'WEB SERVER\n\nEmbedded Jetty 11\nLibraryServlet\nViews (HTML rendering)\nLibraryRepository\nPBKDF2 authentication',ACCENT,10)
box(ax,75,48,21,25,'DATABASE SERVER\n\nMariaDB 11.4.5\nMySQL protocol\nInnoDB tables\nForeign keys + transactions',PAPER,10)
arrow(ax,28,62,38,62,'HTTP request');arrow(ax,38,56,28,56,'HTML / redirect');arrow(ax,65,62,75,62,'JDBC / SQL');arrow(ax,75,56,65,56,'Result sets')
ax.text(50,25,'Cross-cutting controls',ha='center',fontsize=11,fontweight='bold')
for x,t in [(22,'HttpSession\nrole checks'),(50,'CSRF tokens\ninput validation'),(78,'Atomic circulation\ntransactions + audit')]: box(ax,x-11,10,22,11,t,PAPER,9)
save(fig,path)

# Module structure
fig,ax,path=canvas('08-module-structure.png'); title(ax,'Module Structure Diagram','Functional decomposition mapped to implemented routes')
box(ax,35,74,30,9,'Campus Library System',ACCENT,11)
modules=[('Authentication',8,54,'Login · logout\nSession · role checks'),('Catalogue',29,54,'Search · filters\nBibliographic details'),('Circulation',50,54,'Borrow · return\nDue dates · overdue status'),('Reservations',71,54,'Create · list\nCancel waiting request'),('Administration',40,25,'Add / edit books\nCopy-total validation'),('Audit & Reporting',66,25,'Activity log\nDashboard metrics')]
for name,x,y,desc in modules:
    box(ax,x,y,21,14,name+'\n\n'+desc,PAPER,9)
    arrow(ax,50,74,x+10.5,y+14)
save(fig,path)

# ER diagram
fig,ax,path=canvas('09-er-diagram.png',(13,8)); title(ax,'Entity Relationship Diagram','Primary keys, foreign keys and cardinality')
entities={
 'USERS':(4,42,22,36,['PK id: BIGINT','username: VARCHAR(50) UQ','password_hash: VARCHAR(255)','full_name: VARCHAR(100)','email: VARCHAR(120)','role: VARCHAR(10)']),
 'BOOKS':(74,35,23,50,['PK id: BIGINT','isbn: VARCHAR(20) UQ','title / author / category','publisher / year / location','total_copies: INT','available_copies: INT','created_at: TIMESTAMP']),
 'LOANS':(37,54,27,34,['PK id: BIGINT','FK user_id: BIGINT','FK book_id: BIGINT','borrowed_at / due_at: DATE','returned_at: DATE NULL','status: VARCHAR(12)']),
 'RESERVATIONS':(34,12,32,27,['PK id: BIGINT','FK user_id: BIGINT','FK book_id: BIGINT','reserved_at: DATE','status: VARCHAR(12)']),
 'ACTIVITY_LOG':(4,5,23,29,['PK id: BIGINT','FK user_id: BIGINT NULL','action: VARCHAR(60)','details: VARCHAR(300)','created_at: TIMESTAMP'])}
for name,(x,y,w,h,fields) in entities.items():
    ax.add_patch(Rectangle((x,y),w,h,facecolor=PAPER,edgecolor=INK,lw=1.2));ax.add_patch(Rectangle((x,y+h-6),w,6,facecolor=ACCENT,edgecolor=INK,lw=1.2));ax.text(x+w/2,y+h-3,name,ha='center',va='center',fontsize=10,fontweight='bold')
    for i,f in enumerate(fields): ax.text(x+1.3,y+h-9-i*4,f,fontsize=8,va='center')
arrow(ax,26,65,37,67,'1       *');arrow(ax,64,64,74,64,'*       1');arrow(ax,26,48,34,29,'1       *');arrow(ax,66,27,74,44,'*       1');arrow(ax,15,42,15,32,'1       *')
save(fig,path)

# Class diagram
fig,ax,path=canvas('10-class-diagram.png',(14,9)); title(ax,'Class Diagram','Java implementation classes and record models')
classes={
 'LibraryApplication':(36,69,28,16,['+main(String[]): void','-server: Jetty Server']),
 'LibraryServlet':(5,41,28,26,['-repository: LibraryRepository','+doGet(req,res): void','+doPost(req,res): void','-login(req,res): void','-validCsrf(req): boolean']),
 'Views':(37,41,25,26,['+login(...): String','+dashboard(...): String','+catalog(...): String','+loans(...): String','+adminBooks(...): String']),
 'LibraryRepository':(68,34,29,34,['-database: Database','+authenticate(...): Optional<User>','+listBooks(...): List<Book>','+borrowBook(...): String','+returnBook(...): String','+reserveBook(...): String','+addBook(...): String','+updateBook(...): String']),
 'Database':(69,9,27,17,['-url / username / password','+start(): void','+getConnection(): Connection','+close(): void']),
 'Models / Passwords':(7,9,46,18,['User · Book · Loan · Reservation · Activity','DashboardStats','Passwords.hash(char[]): String','Passwords.verify(char[],String): boolean'])}
for name,(x,y,w,h,methods) in classes.items():
    ax.add_patch(Rectangle((x,y),w,h,facecolor=PAPER,edgecolor=INK));ax.add_patch(Rectangle((x,y+h-5),w,5,facecolor=ACCENT,edgecolor=INK));ax.text(x+w/2,y+h-2.5,name,ha='center',va='center',fontsize=9,fontweight='bold')
    for i,m in enumerate(methods): ax.text(x+1,y+h-7.5-i*3.5,m,fontsize=7.2)
arrow(ax,50,69,50,67,'creates');arrow(ax,36,74,19,67,'configures');arrow(ax,33,54,37,54,'renders');arrow(ax,33,47,68,47,'calls');arrow(ax,82,34,82,26,'JDBC');arrow(ax,33,45,68,38,'uses models');arrow(ax,30,41,30,27,'uses')
save(fig,path)

# Sequence diagrams for every application endpoint
sequences=[
 ('11-sequence-login.png','POST /login','Submit credentials',[('Browser','Servlet','POST username + password + CSRF'),('Servlet','Repository','authenticate(username,password)'),('Repository','MySQL','SELECT user; verify PBKDF2 hash'),('Servlet','MySQL','INSERT USER_LOGIN audit event'),('Servlet','Browser','Create session; redirect /dashboard')]),
 ('12-sequence-dashboard.png','GET /dashboard','Load role-specific overview',[('Browser','Servlet','GET /dashboard with session cookie'),('Servlet','Repository','stats(userId?) + listLoans(ACTIVE)'),('Repository','MySQL','SELECT aggregates and current loans'),('Servlet','Browser','HTML dashboard or redirect /login')]),
 ('13-sequence-catalog.png','GET /catalog','Search and filter the collection',[('Browser','Servlet','GET q + category + availability'),('Servlet','Repository','listBooks(filters); categories()'),('Repository','MySQL','Parameterized SELECT with predicates'),('Servlet','Browser','Catalogue table and live availability')]),
 ('14-sequence-borrow.png','POST /loans/borrow','Borrow an available copy',[('Browser','Servlet','POST bookId + CSRF'),('Servlet','Repository','borrowBook(userId,bookId)'),('Repository','MySQL','BEGIN; SELECT FOR UPDATE; duplicate check'),('Repository','MySQL','INSERT loan; UPDATE stock; INSERT audit; COMMIT'),('Servlet','Browser','Redirect /loans or validation feedback')]),
 ('15-sequence-loans.png','GET /loans','List personal or all loans',[('Browser','Servlet','GET /loans?status=...'),('Servlet','Repository','listLoans(roleScope,status)'),('Repository','MySQL','SELECT loans JOIN users JOIN books'),('Servlet','Browser','Loan register with return actions')]),
 ('16-sequence-return.png','POST /loans/return','Return a borrowed copy',[('Browser','Servlet','POST loanId + CSRF'),('Servlet','Repository','returnBook(userId,loanId,isAdmin)'),('Repository','MySQL','BEGIN; lock loan; verify owner and ACTIVE'),('Repository','MySQL','UPDATE loan + stock; INSERT audit; COMMIT'),('Servlet','Browser','Redirect with confirmation')]),
 ('17-sequence-reserve-create.png','POST /reservations/create','Reserve an unavailable title',[('Browser','Servlet','POST bookId + CSRF'),('Servlet','Repository','reserveBook(userId,bookId)'),('Repository','MySQL','Lock book; verify zero stock and no duplicate'),('Repository','MySQL','INSERT WAITING reservation + audit; COMMIT'),('Servlet','Browser','Redirect /reservations')]),
 ('18-sequence-reservations.png','GET /reservations','List personal reservations',[('Browser','Servlet','GET /reservations'),('Servlet','Repository','listReservations(userId)'),('Repository','MySQL','SELECT reservations JOIN books'),('Servlet','Browser','Waiting and cancelled request table')]),
 ('19-sequence-reserve-cancel.png','POST /reservations/cancel','Cancel a waiting reservation',[('Browser','Servlet','POST reservationId + CSRF'),('Servlet','Repository','cancelReservation(userId,id)'),('Repository','MySQL','UPDATE matching WAITING owner record'),('Repository','MySQL','INSERT audit event; COMMIT'),('Servlet','Browser','Redirect with cancelled status')]),
 ('20-sequence-logout.png','POST /logout','Sign out and invalidate session',[('Browser','Servlet','POST logout + CSRF'),('Servlet','MySQL','INSERT USER_LOGOUT audit event'),('Servlet','Servlet','Invalidate HttpSession'),('Servlet','Browser','Redirect /login')]),
 ('21-sequence-admin-books.png','GET /admin/books','Open catalogue management',[('Browser','Servlet','GET /admin/books?q=...'),('Servlet','Servlet','Verify ADMIN role'),('Servlet','Repository','listBooks(query)'),('Repository','MySQL','SELECT catalogue records'),('Servlet','Browser','Management table or HTTP 403')]),
 ('22-sequence-book-add.png','POST /admin/books/add','Add a catalogue record',[('Browser','Servlet','POST bibliographic fields + CSRF'),('Servlet','Repository','Validate ADMIN and required values'),('Repository','MySQL','INSERT book with unique ISBN'),('Repository','MySQL','INSERT BOOK_ADDED audit; COMMIT'),('Servlet','Browser','Success or duplicate-ISBN feedback')]),
 ('23-sequence-book-edit.png','POST /admin/books/edit','Edit details and copy totals',[('Browser','Servlet','POST bookId + fields + CSRF'),('Servlet','Repository','updateBook(...)'),('Repository','MySQL','Lock book; calculate copies on loan'),('Repository','MySQL','UPDATE valid record + audit; COMMIT'),('Servlet','Browser','Updated record or stock validation error')]),
 ('24-sequence-activity.png','GET /admin/activity','Review the audit trail',[('Browser','Servlet','GET /admin/activity'),('Servlet','Servlet','Verify ADMIN role'),('Servlet','Repository','listActivity()'),('Repository','MySQL','SELECT latest 100 events LEFT JOIN users'),('Servlet','Browser','Chronological audit table')]),
 ('25-sequence-health.png','GET /health','Check service availability',[('Browser','Servlet','GET /health'),('Servlet','Servlet','Confirm routing is active'),('Servlet','Browser','200 JSON: status, database, service')])]
for filename,endpoint,summary,messages in sequences:
    fig,ax,path=canvas(filename,(12,7)); title(ax,'Sequence Diagram: '+endpoint,summary)
    actors=['Browser','Servlet','Repository','MySQL']; xs=[12,37,63,88]
    for x,a in zip(xs,actors):
        box(ax,x-8,77,16,7,a,ACCENT if a=='Servlet' else PAPER,9); ax.plot([x,x],[12,77],c=MUTED,lw=.8,ls='--')
    for i,(src,dst,msg) in enumerate(messages):
        y=69-i*11; x1=xs[actors.index(src)];x2=xs[actors.index(dst)]
        if src==dst:
            arrow(ax,x1,y,x1+7,y-4,msg);ax.text(x1-1,y-6,msg,fontsize=7.5,ha='left')
        else:
            arrow(ax,x1,y,x2,y,msg)
    save(fig,path)

# Annotated instruction-manual images with visible arrows
FONT='/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
def annotate(source,target,name,points):
    im=Image.open(ROOT/'evidence/screenshots'/source).convert('RGB'); d=ImageDraw.Draw(im)
    font=ImageFont.truetype(FONT,max(22,im.width//55))
    for n,(x,y,tx,ty) in enumerate(points,1):
        x=int(x*im.width);y=int(y*im.height);tx=int(tx*im.width);ty=int(ty*im.height)
        d.line((x,y,tx,ty),fill=RED,width=6)
        import math
        angle=math.atan2(ty-y,tx-x); size=18
        p1=(tx,ty);p2=(tx-size*math.cos(angle-.55),ty-size*math.sin(angle-.55));p3=(tx-size*math.cos(angle+.55),ty-size*math.sin(angle+.55))
        d.polygon([p1,p2,p3],fill=RED)
        d.ellipse((x-20,y-20,x+20,y+20),fill=RED); d.text((x,y),str(n),font=font,fill='white',anchor='mm')
    im.save(OUT/name)

annotate('01-login.png',None,'manual-login-inputs.png',[(.12,.35,.60,.42),(.12,.50,.60,.50)])
annotate('01-login.png',None,'manual-login-button.png',[(.22,.75,.64,.58)])
annotate('02-student-dashboard.png',None,'manual-dashboard.png',[(.85,.25,.52,.33)])
annotate('04-catalogue-search.png',None,'manual-search.png',[(.20,.25,.25,.38),(.78,.28,.86,.39)])
annotate('04-catalogue-search.png',None,'manual-borrow-select.png',[(.75,.72,.92,.58)])
annotate('06-borrow-confirmation.png',None,'manual-borrow-confirm.png',[(.15,.80,.70,.74)])
annotate('07-borrow-success.png',None,'manual-borrow-result.png',[(.12,.15,.30,.14)])
annotate('09-reserve-confirmation.png',None,'manual-reserve-confirm.png',[(.15,.80,.70,.74)])
annotate('10-reservation-success.png',None,'manual-reservation-list.png',[(.85,.25,.55,.55)])
annotate('12-cancel-reservation-confirmation.png',None,'manual-reserve-cancel.png',[(.15,.80,.70,.74)])
annotate('14-return-confirmation.png',None,'manual-return-confirm.png',[(.15,.80,.70,.74)])
annotate('15-return-success.png',None,'manual-return-result.png',[(.12,.15,.30,.14)])
annotate('18-admin-books.png',None,'manual-add-open.png',[(.75,.25,.91,.39)])
annotate('19-add-book-dialog.png',None,'manual-add-fields.png',[(.15,.25,.30,.38),(.85,.65,.73,.69),(.15,.85,.66,.78)])
annotate('20-add-book-success.png',None,'manual-add-result.png',[(.12,.15,.30,.14)])
annotate('22-edit-book-dialog.png',None,'manual-edit-fields.png',[(.15,.30,.30,.40),(.85,.65,.73,.69),(.15,.85,.66,.78)])
annotate('23-edit-book-success.png',None,'manual-edit-result.png',[(.12,.15,.30,.14)])
annotate('25-admin-loans.png',None,'manual-admin-loans.png',[(.85,.25,.55,.50)])
annotate('26-activity-log.png',None,'manual-activity.png',[(.85,.25,.55,.50)])
print('Generated diagrams and annotated evidence in',OUT)

annotate('07-borrow-success.png',None,'manual-return-select.png',[(.82,.72,.92,.56)])
annotate('17-admin-dashboard.png',None,'manual-index-open.png',[(.70,.18,.88,.045)])
annotate('27-library-index.png',None,'manual-index-select.png',[(.30,.75,.82,.53)])
annotate('17-admin-dashboard.png',None,'manual-account.png',[(.72,.18,.95,.045)])
annotate('29-account-menu.png',None,'manual-signout.png',[(.60,.50,.88,.27)])
