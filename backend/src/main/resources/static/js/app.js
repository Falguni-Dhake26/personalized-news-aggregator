import {
  auth, firebaseReady, onAuthStateChanged, signOut, createUserWithEmailAndPassword,
  signInWithEmailAndPassword, sendPasswordResetEmail, signInWithPopup, GoogleAuthProvider,
} from './firebase.js'
import { api } from './api.js'
import { createCard } from './card.js'
import { stopAllSpeech } from './speech.js'

const PAGE_SIZE = 12
const $ = (id) => document.getElementById(id)

// Everything the page needs to remember
const state = {
  me: null,
  category: 'all',
  text: '',
  page: 0,
  latestId: null,
  chosenTopics: [],
  loadId: 0,
}

// ---------- Small helpers ----------
let toastTimer
function showMessage(message) {
  $('toast').textContent = message
  $('toast').hidden = false
  clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { $('toast').hidden = true }, 6000)
}

function show(view) {
  $('loading').hidden = view !== 'loading'
  $('login-view').hidden = view !== 'login'
  $('app-view').hidden = view !== 'app'
}

// ---------- Dark mode ----------
function setTheme(dark) {
  document.body.classList.toggle('dark', dark)
  $('theme-button').textContent = dark ? 'Light' : 'Dark'
  try { localStorage.setItem('theme', dark ? 'dark' : 'light') } catch { /* storage blocked */ }
}
try { setTheme(localStorage.getItem('theme') === 'dark') } catch { setTheme(false) }
$('theme-button').addEventListener('click', () => setTheme(!document.body.classList.contains('dark')))

// ---------- Login page ----------
const LOGIN_ERRORS = {
  'auth/invalid-credential': 'Email or password is wrong.',
  'auth/email-already-in-use': 'This email already has an account. Please log in.',
  'auth/weak-password': 'Use a stronger password with at least 6 characters.',
  'auth/too-many-requests': 'Too many tries. Please wait a few minutes.',
  'auth/operation-not-allowed': 'This login method is not turned on in Firebase.',
  'auth/popup-closed-by-user': 'The Google window was closed.',
}
let creatingAccount = false

async function runLogin(action, success = '') {
  $('login-message').textContent = ''
  document.querySelectorAll('#login-form button').forEach((b) => { b.disabled = true })
  try {
    await action()
    $('login-message').textContent = success
  } catch (error) {
    $('login-message').textContent = LOGIN_ERRORS[error.code] || 'Could not complete this. Please try again.'
  } finally {
    document.querySelectorAll('#login-form button').forEach((b) => { b.disabled = false })
  }
}

$('switch-mode').addEventListener('click', () => {
  creatingAccount = !creatingAccount
  $('login-title').textContent = creatingAccount ? 'Create account' : 'Log in'
  $('login-button').textContent = creatingAccount ? 'Create account' : 'Log in'
  $('switch-mode').textContent = creatingAccount ? 'I have an account' : 'Create an account'
  $('forgot').hidden = creatingAccount
  $('password').autocomplete = creatingAccount ? 'new-password' : 'current-password'
  $('login-message').textContent = ''
})

$('login-form').addEventListener('submit', (event) => {
  event.preventDefault()
  const action = creatingAccount ? createUserWithEmailAndPassword : signInWithEmailAndPassword
  runLogin(() => action(auth, $('email').value, $('password').value))
})

$('google-button').addEventListener('click', () => runLogin(() => signInWithPopup(auth, new GoogleAuthProvider())))

$('forgot').addEventListener('click', () => {
  if (!$('email').value) { $('login-message').textContent = 'Type your email first.'; return }
  runLogin(() => sendPasswordResetEmail(auth, $('email').value),
    'If this email has an account, a reset link is on its way.')
})

$('logout-button').addEventListener('click', () => { stopAllSpeech(); signOut(auth) })

// ---------- Tabs ----------
function openTab(name) {
  stopAllSpeech()
  document.querySelectorAll('.tab').forEach((tab) => tab.classList.toggle('active', tab.dataset.tab === name))
  for (const tab of ['news', 'saved', 'stats', 'topics']) $(tab + '-tab').hidden = tab !== name
  if (name === 'news') loadNews()
  if (name === 'saved') loadSaved()
  if (name === 'stats') loadStats()
  if (name === 'topics') showTopics()
}
document.querySelectorAll('.tab').forEach((tab) => tab.addEventListener('click', () => openTab(tab.dataset.tab)))

// ---------- News list ----------
function cardOptions(list, emptyText, statusId) {
  return {
    showMessage,
    onHidden: () => { if (!list.children.length) $(statusId).textContent = emptyText },
    onUnsaved: list.id === 'saved-list' ? (card) => { card.remove(); if (!list.children.length) $(statusId).textContent = emptyText } : null,
  }
}

function newsRequest(page) {
  return state.category === 'all' && !state.text ? api.feed(page) : api.search(state.category, state.text, page)
}

function showHeading() {
  let heading = 'Picked for you'
  if (state.text) heading = 'Results for “' + state.text + '”'
  else if (state.category !== 'all') heading = 'Latest'
  if (state.category !== 'all') heading += ' in ' + state.category
  $('news-heading').textContent = heading
  $('clear-search').hidden = !state.text
}

async function loadNews(more = false) {
  const loadId = ++state.loadId
  const list = $('news-list')
  if (!more) { stopAllSpeech(); list.replaceChildren(); state.page = 0 } else { state.page++ }
  showHeading()
  $('load-more').hidden = true
  $('news-status').textContent = 'Loading stories…'
  try {
    const articles = await newsRequest(state.page)
    if (loadId !== state.loadId) return
    const shown = new Set([...list.children].map((card) => card.dataset.id))
    for (const article of articles) {
      if (shown.has(String(article.id))) continue
      const card = createCard(article, cardOptions(list, 'No stories found.', 'news-status'))
      card.dataset.id = article.id
      list.append(card)
    }
    $('news-status').textContent = list.children.length ? ''
      : 'No stories found. If you just started the backend, wait a minute and reload.'
    $('load-more').hidden = articles.length < PAGE_SIZE
  } catch {
    if (loadId !== state.loadId) return
    $('news-status').textContent = ''
    showMessage('Could not load news. Check that the backend is running.')
  }
}

$('load-more').addEventListener('click', () => loadNews(true))

function showCategories() {
  const box = $('categories')
  box.replaceChildren()
  for (const name of ['all', ...state.me.categories]) {
    const chip = document.createElement('button')
    chip.type = 'button'
    chip.className = 'chip' + (state.category === name ? ' active' : '')
    chip.textContent = name
    chip.setAttribute('aria-pressed', state.category === name)
    chip.addEventListener('click', () => { state.category = name; showCategories(); loadNews() })
    box.append(chip)
  }
}

function search(text) {
  $('search-input').value = text
  state.text = text.trim()
  state.category = 'all'
  showCategories()
  openTab('news')
  window.scrollTo({ top: 0 })
}
$('search-form').addEventListener('submit', (event) => { event.preventDefault(); search($('search-input').value) })
$('clear-search').addEventListener('click', () => search(''))

async function loadTrending() {
  const box = $('trending')
  box.replaceChildren()
  try {
    const words = await api.trending()
    if (!words.length) return
    const label = document.createElement('strong')
    label.textContent = 'Trending:'
    box.append(label)
    for (const word of words) {
      const button = document.createElement('button')
      button.type = 'button'
      button.textContent = word
      button.addEventListener('click', () => search(word))
      box.append(button)
    }
  } catch { /* trending is optional */ }
}

// Every minute, ask the backend if newer articles have arrived.
async function checkLatest() {
  try {
    const { id } = await api.latestId()
    if (state.latestId === null) state.latestId = id
    else $('new-stories').hidden = id <= state.latestId
  } catch { /* try again next minute */ }
}
$('new-stories').addEventListener('click', () => {
  state.latestId = null
  $('new-stories').hidden = true
  checkLatest()
  loadTrending()
  loadNews()
})

// ---------- Saved ----------
async function loadSaved() {
  const list = $('saved-list')
  list.replaceChildren()
  $('saved-status').textContent = 'Loading…'
  try {
    const articles = await api.saved()
    for (const article of articles) list.append(createCard(article, cardOptions(list, 'No saved stories yet.', 'saved-status')))
    $('saved-status').textContent = articles.length ? '' : 'No saved stories yet. Press Save on any story to keep it here.'
  } catch {
    $('saved-status').textContent = ''
    showMessage('Could not load your saved stories.')
  }
}

// ---------- My activity ----------
async function loadStats() {
  $('stats-summary').textContent = 'Loading…'
  $('stats-bars').replaceChildren()
  try {
    const stats = await api.stats()
    $('stats-summary').textContent = stats.read + ' read, ' + stats.saved + ' saved, ' + stats.hidden + ' hidden'
    const rows = Object.entries(stats.readsPerCategory).sort((a, b) => b[1] - a[1])
    if (!rows.length) {
      const empty = document.createElement('p')
      empty.className = 'muted'
      empty.textContent = 'Open a few stories and your topics will show here.'
      $('stats-bars').append(empty)
    }
    const highest = rows.length ? rows[0][1] : 1
    for (const [name, count] of rows) {
      const row = document.createElement('div')
      row.className = 'bar-row'
      const label = document.createElement('span')
      label.textContent = name
      const bar = document.createElement('div')
      bar.className = 'bar'
      const fill = document.createElement('div')
      fill.style.width = (count / highest) * 100 + '%'
      bar.append(fill)
      const number = document.createElement('span')
      number.textContent = count
      row.append(label, bar, number)
      $('stats-bars').append(row)
    }
  } catch {
    $('stats-summary').textContent = ''
    showMessage('Could not load your reading activity.')
  }
}

// ---------- Topics ----------
function showTopics() {
  state.chosenTopics = [...state.me.interests]
  const box = $('topic-list')
  box.replaceChildren()
  for (const name of state.me.categories) {
    const chip = document.createElement('button')
    chip.type = 'button'
    chip.className = 'chip'
    chip.textContent = name
    const refresh = () => {
      const on = state.chosenTopics.includes(name)
      chip.classList.toggle('active', on)
      chip.setAttribute('aria-pressed', on)
      $('save-topics').disabled = state.chosenTopics.length === 0
    }
    chip.addEventListener('click', () => {
      state.chosenTopics = state.chosenTopics.includes(name)
        ? state.chosenTopics.filter((topic) => topic !== name) : [...state.chosenTopics, name]
      refresh()
    })
    refresh()
    box.append(chip)
  }
}

$('save-topics').addEventListener('click', async () => {
  $('save-topics').disabled = true
  try {
    await api.saveInterests(state.chosenTopics)
    state.me.interests = [...state.chosenTopics]
    search('')
  } catch {
    showMessage('Could not save your topics. Please try again.')
  } finally {
    $('save-topics').disabled = false
  }
})

// ---------- Start ----------
let latestTimer
async function startApp() {
  show('app')
  try {
    state.me = await api.me()
  } catch (error) {
    showMessage(error.status === 401
      ? 'The backend could not check your login. Check the Firebase key file.'
      : 'The backend is not running. Start it and reload this page.')
    return
  }
  state.category = 'all'
  state.text = ''
  state.latestId = null
  showCategories()
  loadTrending()
  checkLatest()
  clearInterval(latestTimer)
  latestTimer = setInterval(checkLatest, 60000)
  openTab(state.me.interests.length ? 'news' : 'topics')
}

if (!firebaseReady) {
  show('none')
  $('loading').hidden = false
  $('loading').textContent = 'Connect Firebase first: open static/js/firebase-config.js and paste your apiKey.'
} else {
  onAuthStateChanged(auth, (user) => {
    if (user) {
      startApp()
    } else {
      clearInterval(latestTimer)
      stopAllSpeech()
      show('login')
    }
  })
}
