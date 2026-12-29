async page => {
  const DIR = '/mnt/agents/output/app/evidence/screenshots';
  const results = [];
  const assert = (condition, message) => { if (!condition) throw new Error(message); };
  const shot = async name => { await page.screenshot({ path: `${DIR}/${name}.png`, fullPage: false }); };
  const body = async () => page.locator('body').innerText();
  const run = async (id, description, fn) => {
    try { await fn(); results.push({ id, description, result: 'PASS' }); console.log(`RESULT ${id} PASS ${description}`); }
    catch (error) { results.push({ id, description, result: 'FAIL', notes: error.message }); console.log(`RESULT ${id} FAIL ${description} :: ${error.message}`); await shot(`FAIL-${id}`); }
  };
  const fillLogin = async (username, password) => {
    await page.locator('#username').fill(username);
    await page.locator('#password').fill(password);
    await page.locator('.login-submit').click();
  };
  const logout = async () => {
    await page.locator('.account-menu summary').click();
    await page.locator('form[action="/logout"] button').click();
  };
  const addBook = async isbn => {
    await page.locator('[data-dialog-open="add-book-dialog"]').click();
    const d = page.locator('#add-book-dialog');
    await d.locator('[name="isbn"]').fill(isbn);
    await d.locator('[name="title"]').fill('Java Web Development Fundamentals');
    await d.locator('[name="author"]').fill('Alex Morgan');
    await d.locator('[name="category"]').fill('Programming');
    await d.locator('[name="publisher"]').fill('Campus Press');
    await d.locator('[name="year"]').fill('2026');
    await d.locator('[name="location"]').fill('A-05-01');
    await d.locator('[name="copies"]').fill('2');
    return d;
  };

  await page.context().clearCookies();
  await page.setViewportSize({ width: 1440, height: 1000 });
  await page.goto('http://localhost:3000/login');

  await run('TC-01', 'Invalid password is rejected with a visible error', async () => {
    await fillLogin('student', 'incorrect-password');
    assert((await body()).includes('The username or password is incorrect.'), 'Invalid-login message missing');
    await shot('03-invalid-login');
  });
  await run('TC-02', 'Valid student credentials open the student dashboard', async () => {
    await fillLogin('student', 'Library123!');
    assert(page.url().endsWith('/dashboard'), 'Student dashboard URL not reached');
    assert((await body()).includes('Good to see you'), 'Student greeting missing');
    await shot('02-student-dashboard');
  });
  await run('TC-03', 'Catalogue title search returns the matching record', async () => {
    await page.goto('http://localhost:3000/catalog?q=Clean+Code');
    assert(await page.locator('tbody tr').count() === 1, 'Expected exactly one search result');
    assert((await page.locator('tbody').innerText()).includes('Robert C. Martin'), 'Expected author missing');
    await shot('04-catalogue-search');
  });
  await run('TC-04', 'Combined discipline and availability filters return only available database titles', async () => {
    await page.goto('http://localhost:3000/catalog?category=Databases&availability=available');
    const text = await page.locator('tbody').innerText();
    assert(text.includes('Database System Concepts') && text.includes('Learning SQL'), 'Filtered database titles missing');
    assert(!text.includes('Clean Code'), 'Out-of-scope title included');
    await shot('05-filtered-catalogue');
  });
  await run('TC-05', 'Borrowing an available title creates a 14-day loan and decrements stock', async () => {
    await page.goto('http://localhost:3000/catalog?q=Clean+Code');
    await page.locator('[data-dialog-open="borrow-dialog"]').click();
    assert(await page.locator('#borrow-dialog').isVisible(), 'Borrow confirmation did not open');
    await shot('06-borrow-confirmation');
    await page.locator('#borrow-dialog button[type="submit"]').click();
    assert((await body()).includes('Borrowed successfully.'), 'Borrow success message missing');
    assert((await body()).includes('Clean Code'), 'New loan missing from register');
    await shot('07-borrow-success');
    await page.goto('http://localhost:3000/catalog?q=Clean+Code');
    assert((await page.locator('tbody').innerText()).includes('2 / 4'), 'Available copies did not decrease from 3 to 2');
  });
  await run('TC-06', 'A duplicate active loan for the same title is rejected', async () => {
    await page.locator('[data-dialog-open="borrow-dialog"]').click();
    await page.locator('#borrow-dialog button[type="submit"]').click();
    assert((await body()).includes('already in the active loan list'), 'Duplicate-loan validation missing');
    await shot('08-duplicate-borrow-error');
  });
  await run('TC-07', 'An unavailable title can be added to the waiting reservations', async () => {
    await page.goto('http://localhost:3000/catalog?q=Computer+Networking');
    await page.locator('[data-dialog-open="reserve-dialog"]').click();
    await shot('09-reserve-confirmation');
    await page.locator('#reserve-dialog button[type="submit"]').click();
    assert((await body()).includes('Reservation added.'), 'Reservation success message missing');
    assert((await body()).includes('Computer Networking'), 'Reserved title missing');
    await shot('10-reservation-success');
  });
  await run('TC-08', 'A duplicate waiting reservation is rejected', async () => {
    await page.goto('http://localhost:3000/catalog?q=Computer+Networking');
    await page.locator('[data-dialog-open="reserve-dialog"]').click();
    await page.locator('#reserve-dialog button[type="submit"]').click();
    assert((await body()).includes('waiting reservation already exists'), 'Duplicate-reservation validation missing');
    await shot('11-duplicate-reservation-error');
  });
  await run('TC-09', 'A waiting reservation can be cancelled', async () => {
    await page.goto('http://localhost:3000/reservations');
    await page.locator('[data-dialog-open="cancel-dialog"]').click();
    await shot('12-cancel-reservation-confirmation');
    await page.locator('#cancel-dialog button[type="submit"]').click();
    assert((await body()).includes('Reservation cancelled.'), 'Cancellation message missing');
    assert((await body()).includes('CANCELLED'), 'Cancelled status missing');
    await shot('13-reservation-cancelled');
  });
  await run('TC-10', 'Returning a loan marks it returned and restores available stock', async () => {
    await page.goto('http://localhost:3000/loans?status=ACTIVE');
    const row = page.locator('tbody tr', { hasText: 'Clean Code' });
    await row.locator('[data-dialog-open="return-dialog"]').click();
    await shot('14-return-confirmation');
    await page.locator('#return-dialog button[type="submit"]').click();
    assert((await body()).includes('Return recorded successfully.'), 'Return success message missing');
    await shot('15-return-success');
    await page.goto('http://localhost:3000/catalog?q=Clean+Code');
    assert((await page.locator('tbody').innerText()).includes('3 / 4'), 'Available copies were not restored to 3');
  });
  await run('TC-11', 'Student access to administrator catalogue management is denied', async () => {
    await page.goto('http://localhost:3000/admin/books');
    assert((await body()).includes('Administrator permission is required'), 'Role-based access control missing');
    await shot('16-student-access-denied');
  });
  await run('TC-12', 'Logout invalidates the current workspace and returns to login', async () => {
    await page.goto('http://localhost:3000/dashboard');
    await logout();
    assert(page.url().endsWith('/login'), 'Logout did not reach login');
    await page.goto('http://localhost:3000/dashboard');
    assert(page.url().endsWith('/login'), 'Protected page remained accessible after logout');
  });
  await run('TC-13', 'Valid administrator credentials open the staff dashboard', async () => {
    await fillLogin('admin', 'Admin123!');
    assert(page.url().endsWith('/dashboard'), 'Admin dashboard URL not reached');
    assert((await body()).includes('The library,'), 'Admin dashboard content missing');
    await shot('17-admin-dashboard');
  });
  await run('TC-14', 'Administrator can add a complete catalogue record', async () => {
    await page.goto('http://localhost:3000/admin/books');
    await shot('18-admin-books');
    const dialog = await addBook('9789999999999');
    await shot('19-add-book-dialog');
    await dialog.locator('button[type="submit"]').click();
    assert((await body()).includes('New catalogue record added.'), 'Add-book success message missing');
    await page.goto('http://localhost:3000/admin/books?q=9789999999999');
    assert((await body()).includes('Java Web Development Fundamentals'), 'Added title missing');
    await shot('20-add-book-success');
  });
  await run('TC-15', 'Adding a duplicate ISBN is rejected', async () => {
    const dialog = await addBook('9789999999999');
    await dialog.locator('button[type="submit"]').click();
    assert((await body()).includes('ISBN already exists'), 'Duplicate-ISBN validation missing');
    await shot('21-duplicate-isbn-error');
  });
  await run('TC-16', 'Administrator can edit bibliographic details and copy totals', async () => {
    await page.goto('http://localhost:3000/admin/books?q=9789999999999');
    await page.locator('[data-edit-book]').click();
    const dialog = page.locator('#edit-book-dialog');
    await shot('22-edit-book-dialog');
    await dialog.locator('[name="title"]').fill('Java Web Development: Fundamentals');
    await dialog.locator('[name="location"]').fill('A-05-02');
    await dialog.locator('[name="copies"]').fill('3');
    await dialog.locator('button[type="submit"]').click();
    assert((await body()).includes('Catalogue record updated.'), 'Edit success message missing');
    assert((await body()).includes('Java Web Development: Fundamentals'), 'Updated title missing');
    assert((await body()).includes('3 / 3'), 'Updated copy total missing');
    await shot('23-edit-book-success');
  });
  await run('TC-17', 'Copy total cannot be lower than copies currently on loan', async () => {
    await page.goto('http://localhost:3000/admin/books?q=Introduction+to+Algorithms');
    await page.locator('[data-edit-book]').click();
    const dialog = page.locator('#edit-book-dialog');
    await dialog.locator('[name="copies"]').fill('0');
    await dialog.locator('button[type="submit"]').click();
    assert((await body()).includes('cannot be lower than the 1 copies currently on loan'), 'Active-loan copy validation missing');
    await shot('24-copy-validation-error');
  });
  await run('TC-18', 'Administrator can record a student return from the full loan register', async () => {
    await page.goto('http://localhost:3000/loans?status=ACTIVE');
    const row = page.locator('tbody tr', { hasText: 'Introduction to Algorithms' });
    await row.locator('[data-dialog-open="return-dialog"]').click();
    await page.locator('#return-dialog button[type="submit"]').click();
    assert((await body()).includes('Return recorded successfully.'), 'Admin return message missing');
    await shot('25-admin-loans');
  });
  await run('TC-19', 'Activity log contains authentication, catalogue and circulation events', async () => {
    await page.goto('http://localhost:3000/admin/activity');
    const text = await body();
    assert(text.includes('USER_LOGIN') && text.includes('BOOK_ADDED') && text.includes('BOOK_RETURNED'), 'Expected audit events missing');
    await shot('26-activity-log');
  });
  await run('TC-20', 'Library index opens and provides a working discipline link', async () => {
    await page.goto('http://localhost:3000/dashboard');
    await page.locator('[data-index-open]').click();
    assert((await page.locator('.index-panel').getAttribute('aria-hidden')) === 'false', 'Index panel did not open');
    await shot('27-library-index');
    await page.locator('.index-panel a[href*="Databases"]').click();
    assert(page.url().includes('/catalog?category=Databases'), 'Index discipline link failed');
  });
  await run('TC-21', 'Mobile dashboard fits the viewport without page-level horizontal overflow', async () => {
    await page.setViewportSize({ width: 390, height: 844 });
    await page.goto('http://localhost:3000/dashboard');
    const sizes = await page.evaluate(() => ({ content: document.documentElement.scrollWidth, viewport: window.innerWidth }));
    assert(sizes.content <= sizes.viewport, `Horizontal overflow ${sizes.content} > ${sizes.viewport}`);
    assert(await page.locator('.main-nav').isVisible(), 'Mobile navigation is not visible');
    await shot('28-mobile-dashboard');
    await page.setViewportSize({ width: 1440, height: 1000 });
  });
  return { total: results.length, passed: results.filter(r => r.result === 'PASS').length, failed: results.filter(r => r.result === 'FAIL').length, results };
}
