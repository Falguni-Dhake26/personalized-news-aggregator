// Reads text aloud one sentence at a time and remembers the position,
// so Resume continues from where the user paused.
// Only one story talks at a time.

let current = null

export function createSpeaker(onChange, onError) {
  const job = { text: '', lang: 'en-IN', position: 0, run: 0 }
  const speaker = { status: 'stopped' }

  function setStatus(status) {
    speaker.status = status
    onChange(status)
  }

  function speakNext() {
    const { text, lang, position, run } = job
    const rest = text.slice(position)
    if (!rest.trim()) return speaker.stop()

    const sentence = (rest.match(/^[\s\S]*?[.!?।](?=\s|$)/) || [rest])[0]
    const voice = new SpeechSynthesisUtterance(sentence)
    voice.lang = lang
    const isCurrent = () => job.run === run

    voice.onboundary = (event) => { if (isCurrent()) job.position = position + event.charIndex }
    voice.onend = () => {
      if (!isCurrent()) return
      job.position = position + sentence.length
      speakNext()
    }
    voice.onerror = () => {
      if (!isCurrent()) return
      speaker.stop()
      onError('This browser could not read the story aloud.')
    }
    window.speechSynthesis.speak(voice)
  }

  speaker.play = (text, lang) => {
    if (!window.speechSynthesis) return onError('This browser cannot read aloud.')
    if (current && current !== speaker) current.stop()
    window.speechSynthesis.cancel()
    job.text = text
    job.lang = lang
    job.position = 0
    job.run++
    current = speaker
    setStatus('playing')
    speakNext()
  }

  speaker.pause = () => {
    job.run++
    window.speechSynthesis.cancel()
    setStatus('paused')
  }

  speaker.resume = () => {
    job.run++
    setStatus('playing')
    speakNext()
  }

  speaker.stop = () => {
    job.run++
    job.position = 0
    if (current === speaker) {
      current = null
      window.speechSynthesis.cancel()
    }
    setStatus('stopped')
  }

  return speaker
}

export function stopAllSpeech() {
  if (current) current.stop()
}
