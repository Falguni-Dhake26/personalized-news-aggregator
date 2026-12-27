import { auth } from './firebase.js'

// Sends a request to Spring Boot with the Firebase login token.
async function call(path, method = 'GET', body) {
  const token = await auth.currentUser.getIdToken()
  const headers = { Authorization: 'Bearer ' + token }
  if (body) headers['Content-Type'] = 'application/json'

  const response = await fetch('/api' + path, { method, headers, body: body && JSON.stringify(body) })
  if (!response.ok) {
    const error = new Error('Request failed (' + response.status + ')')
    error.status = response.status
    throw error
  }
  return response.status === 204 ? null : response.json()
}

export const api = {
  me: () => call('/me'),
  saveInterests: (interests) => call('/me/interests', 'PUT', { interests }),
  feed: (page) => call('/news/feed?page=' + page),
  search: (category, text, page) => call('/news?' + new URLSearchParams({ category, q: text, page })),
  saved: () => call('/news/saved'),
  trending: () => call('/news/trending'),
  stats: () => call('/news/stats'),
  latestId: () => call('/news/latest-id'),
  addAction: (id, type) => call('/news/' + id + '/actions/' + type, 'PUT'),
  removeAction: (id, type) => call('/news/' + id + '/actions/' + type, 'DELETE'),
  explain: (id, language) => call('/news/' + id + '/explain?language=' + language, 'POST'),
}
