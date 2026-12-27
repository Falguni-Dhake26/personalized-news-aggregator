import { initializeApp } from 'https://www.gstatic.com/firebasejs/13.5.1/firebase-app.js'
import {
  getAuth, onAuthStateChanged, signOut, createUserWithEmailAndPassword, signInWithEmailAndPassword,
  sendPasswordResetEmail, signInWithPopup, GoogleAuthProvider,
} from 'https://www.gstatic.com/firebasejs/13.5.1/firebase-auth.js'
import { firebaseConfig } from './firebase-config.js'

export const firebaseReady = Boolean(firebaseConfig.apiKey && !firebaseConfig.apiKey.startsWith('PASTE'))
export const auth = firebaseReady ? getAuth(initializeApp(firebaseConfig)) : null

export {
  onAuthStateChanged, signOut, createUserWithEmailAndPassword, signInWithEmailAndPassword,
  sendPasswordResetEmail, signInWithPopup, GoogleAuthProvider,
}
