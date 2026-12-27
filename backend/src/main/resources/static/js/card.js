import { api } from './api.js'
import { createSpeaker } from './speech.js'

const VOICES = { English: 'en-IN', Hindi: 'hi-IN', Marathi: 'mr-IN' }

function timeAgo(date) {
  const minutes = Math.max(0, Math.round((Date.now() - new Date(date)) / 60000))
  if (minutes < 60) return minutes + ' min ago'
  const hours = Math.round(minutes / 60)
  return hours < 24 ? hours + ' h ago' : Math.round(hours / 24) + ' d ago'
}

/**
 * Builds one news card from the template.
 * textContent is used everywhere, so text from news sites can never run as code.
 */
export function createCard(article, { showMessage, onHidden, onUnsaved }) {
  const card = document.getElementById('card-template').content.firstElementChild.cloneNode(true)
  const $ = (selector) => card.querySelector(selector)
  let explanation = null

  const image = $('.card-image')
  if (article.imageUrl) {
    image.src = article.imageUrl
    image.addEventListener('error', () => image.remove())
  } else {
    image.remove()
  }

  $('.category').textContent = article.category
  $('.source').textContent = article.source
  $('.time').textContent = timeAgo(article.publishedAt)
  const link = $('.title a')
  link.textContent = article.title
  link.href = article.link
  $('.summary').textContent = article.summary || ''
  $('.reason').textContent = article.reason || ''

  // ----- Read -----
  function showRead() { $('.read-mark').textContent = article.read ? ' · Read' : '' }
  showRead()
  function markRead() {
    if (article.read) return
    article.read = true
    showRead()
    api.addAction(article.id, 'READ').catch(() => { article.read = false; showRead() })
  }
  link.addEventListener('click', markRead)
  link.addEventListener('auxclick', markRead)

  // ----- Save -----
  const saveButton = $('.save')
  function showSaved() {
    saveButton.textContent = article.saved ? 'Saved' : 'Save'
    saveButton.classList.toggle('saved', article.saved)
    saveButton.setAttribute('aria-pressed', article.saved)
  }
  showSaved()
  saveButton.addEventListener('click', async () => {
    try {
      if (article.saved) await api.removeAction(article.id, 'SAVE')
      else await api.addAction(article.id, 'SAVE')
      article.saved = !article.saved
      showSaved()
      if (!article.saved && onUnsaved) onUnsaved(card)
    } catch {
      showMessage('Could not update your saved list. Please try again.')
    }
  })

  // ----- Not for me -----
  $('.hide').addEventListener('click', async () => {
    try {
      await api.addAction(article.id, 'HIDE')
      speaker.stop()
      card.remove()
      onHidden()
    } catch {
      showMessage('Could not hide this story. Please try again.')
    }
  })

  // ----- Explain with AI -----
  const explainButton = $('.explain')
  explainButton.addEventListener('click', async () => {
    const language = $('.language').value
    explainButton.disabled = true
    explainButton.classList.add('loading')
    explainButton.textContent = '✦ Explaining…'
    try {
      const result = await api.explain(article.id, language)
      explanation = { text: result.text, language }
      $('.explanation-text').textContent = result.text
      $('.explanation-text').lang = VOICES[language]
      $('.explanation').hidden = false
    } catch (error) {
      showMessage(error.status === 503
        ? 'AI is not set up yet. Add GEMINI_API_KEY to the backend.'
        : 'AI could not explain this story now. Please try again.')
    } finally {
      explainButton.disabled = false
      explainButton.classList.remove('loading')
      explainButton.textContent = '✦ Explain with AI'
    }
  })

  // ----- Listen, Pause, Resume, Stop -----
  const speaker = createSpeaker((status) => {
    $('.listen').hidden = status !== 'stopped'
    $('.pause').hidden = status !== 'playing'
    $('.resume').hidden = status !== 'paused'
    $('.stop').hidden = status === 'stopped'
  }, showMessage)

  $('.listen').addEventListener('click', () => {
    // Read the headline first, then the AI explanation if there is one.
    if (explanation) speaker.play(article.title + '. ' + explanation.text, VOICES[explanation.language])
    else speaker.play(article.title + '. ' + (article.summary || ''), VOICES.English)
  })
  $('.pause').addEventListener('click', speaker.pause)
  $('.resume').addEventListener('click', speaker.resume)
  $('.stop').addEventListener('click', speaker.stop)

  return card
}
