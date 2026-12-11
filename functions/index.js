const { onRequest } = require("firebase-functions/v2/https");
const { onDocumentCreated, onDocumentDeleted } = require("firebase-functions/v2/firestore");
const { defineSecret } = require("firebase-functions/params");
const admin = require("firebase-admin");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const cloudinary = require("cloudinary").v2;

admin.initializeApp();

const DATABASE_ID = "ai-studio-android-lyvel-f0cb11f3-546d-4b66-9567-19187502bc57";

// Store secrets via:
//   firebase functions:secrets:set CLOUDINARY_CLOUD_NAME
//   firebase functions:secrets:set CLOUDINARY_API_KEY
//   firebase functions:secrets:set CLOUDINARY_API_SECRET
const CLOUDINARY_CLOUD_NAME = defineSecret("CLOUDINARY_CLOUD_NAME");
const CLOUDINARY_API_KEY = defineSecret("CLOUDINARY_API_KEY");
const CLOUDINARY_API_SECRET = defineSecret("CLOUDINARY_API_SECRET");

const ALLOWED_FOLDERS = new Set([
  "lyvel_posts",
  "lyvel_videos",
  "lyvel_stories",
  "lyvel_avatars",
  "lyvel_chats"
]);

function configureCloudinary() {
  cloudinary.config({
    cloud_name: CLOUDINARY_CLOUD_NAME.value(),
    api_key: CLOUDINARY_API_KEY.value(),
    api_secret: CLOUDINARY_API_SECRET.value(),
    secure: true
  });
}

async function verifyBearerUser(req) {
  const authHeader = req.headers.authorization || "";
  if (!authHeader.startsWith("Bearer ")) {
    throw new Error("UNAUTHENTICATED");
  }
  const idToken = authHeader.slice(7).trim();
  return admin.auth().verifyIdToken(idToken);
}

/**
 * Generates a short-lived signed Cloudinary upload payload.
 * Chat uploads (`lyvel_chats`) enforce `type: "authenticated"` so media is never publicly accessible by guessing URLs.
 */
exports.signCloudinaryUpload = onRequest(
  { secrets: [CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY, CLOUDINARY_API_SECRET] },
  async (req, res) => {
    try {
      if (req.method !== "POST") {
        return res.status(405).json({ error: "Method Not Allowed" });
      }
      await verifyBearerUser(req);
      configureCloudinary();

      const folder = String(req.body.folder || "lyvel_posts").trim();
      if (!ALLOWED_FOLDERS.has(folder)) {
        return res.status(400).json({ error: "Invalid upload folder." });
      }

      const isPrivateChat = folder === "lyvel_chats";
      const timestamp = Math.floor(Date.now() / 1000);
      const paramsToSign = {
        timestamp,
        folder,
        ...(isPrivateChat ? { type: "authenticated" } : {})
      };

      const signature = cloudinary.utils.api_sign_request(
        paramsToSign,
        CLOUDINARY_API_SECRET.value()
      );

      return res.status(200).json({
        cloudName: CLOUDINARY_CLOUD_NAME.value(),
        apiKey: CLOUDINARY_API_KEY.value(),
        timestamp,
        folder,
        type: isPrivateChat ? "authenticated" : "upload",
        signature
      });
    } catch (err) {
      const code = err.message === "UNAUTHENTICATED" ? 401 : 500;
      return res.status(code).json({ error: err.message || "Signing failed" });
    }
  }
);

/**
 * Issues a short-lived signed URL for authenticated chat images/videos.
 */
exports.getSignedChatMediaUrl = onRequest(
  { secrets: [CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY, CLOUDINARY_API_SECRET] },
  async (req, res) => {
    try {
      await verifyBearerUser(req);
      configureCloudinary();

      const publicId = String(req.query.publicId || req.body?.publicId || "").trim();
      const resourceType = req.query.resourceType === "video" ? "video" : "image";
      if (!publicId || !publicId.startsWith("lyvel_chats/")) {
        return res.status(400).json({ error: "Invalid chat media publicId" });
      }

      const signedUrl = cloudinary.url(publicId, {
        resource_type: resourceType,
        type: "authenticated",
        sign_url: true,
        expires_at: Math.floor(Date.now() / 1000) + 3600
      });
      return res.status(200).json({ signedUrl });
    } catch (err) {
      const code = err.message === "UNAUTHENTICATED" ? 401 : 500;
      return res.status(code).json({ error: err.message || "Failed to sign chat media URL" });
    }
  }
);

/**
 * Server-side media deletion when a Firestore post is deleted.
 * Deletes from Cloudinary (using cloudinaryPublicId) or legacy Firebase Storage.
 */
exports.cleanupDeletedPostMedia = onDocumentDeleted(
  {
    document: "posts/{postId}",
    database: "ai-studio-android-lyvel-f0cb11f3-546d-4b66-9567-19187502bc57",
    secrets: [CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY, CLOUDINARY_API_SECRET]
  },
  async (event) => {
    const data = event.data?.data();
    if (!data) return;

    const publicId = data.cloudinaryPublicId;
    const resourceType = data.type === "video" ? "video" : "image";

    if (publicId) {
      configureCloudinary();
      await cloudinary.uploader.destroy(publicId, {
        resource_type: resourceType,
        invalidate: true
      });
    }
  }
);

exports.cleanupDeletedStoryMedia = onDocumentDeleted(
  {
    document: "stories/{storyId}",
    database: DATABASE_ID,
    secrets: [CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY, CLOUDINARY_API_SECRET]
  },
  async (event) => {
    const data = event.data?.data();
    if (!data) return;

    const publicId = data.cloudinaryPublicId;
    const resourceType = data.mediaType === "video" ? "video" : "image";

    if (publicId) {
      configureCloudinary();
      await cloudinary.uploader.destroy(publicId, {
        resource_type: resourceType,
        invalidate: true
      });
    }
  }
);

/**
 * Sends a push notification to chat participants when a new message is created.
 * Enforces blockedUsers (both directions), muted chats, and notificationsEnabled opt-out before sending.
 */
exports.onChatMessageCreated = onDocumentCreated(
  {
    document: "chats/{chatId}/messages/{messageId}",
    database: DATABASE_ID
  },
  async (event) => {
    const data = event.data?.data();
    if (!data || data.deletedForEveryone === true) return;

    const { chatId, messageId } = event.params;
    const senderId = String(data.senderId || "").trim();
    if (!senderId) return;

    const db = getFirestore(admin.app(), DATABASE_ID);
    const chatSnap = await db.doc(`chats/${chatId}`).get();
    if (!chatSnap.exists) return;

    const chatData = chatSnap.data() || {};
    const participantIds = Array.isArray(chatData.participantIds) ? chatData.participantIds : [];
    const mutedBy = Array.isArray(chatData.mutedBy) ? chatData.mutedBy : [];
    const recipients = participantIds.filter((uid) => typeof uid === "string" && uid.trim() && uid !== senderId);
    if (recipients.length === 0) return;

    const senderName = String(data.senderName || "New Message").trim() || "New Message";
    const rawText = String(data.text || "").trim();
    const body = rawText
      ? rawText.slice(0, 180)
      : data.mediaType === "video"
        ? "Sent a video"
        : "Sent a photo";

    await Promise.all(
      recipients.map(async (recipientId) => {
        if (mutedBy.includes(recipientId)) {
          return;
        }

        const [blockedByRecipient, recipientBlockedBySender] = await Promise.all([
          db.doc(`users/${recipientId}/blockedUsers/${senderId}`).get(),
          db.doc(`users/${senderId}/blockedUsers/${recipientId}`).get()
        ]);
        if (blockedByRecipient.exists || recipientBlockedBySender.exists) {
          return;
        }

        const recipientSnap = await db.doc(`users/${recipientId}`).get();
        if (!recipientSnap.exists) return;

        const recipientData = recipientSnap.data() || {};
        if (recipientData.notificationsEnabled === false) {
          return;
        }

        const fcmToken = typeof recipientData.fcmToken === "string" ? recipientData.fcmToken.trim() : "";
        if (!fcmToken) {
          return;
        }

        try {
          await admin.messaging().send({
            token: fcmToken,
            notification: {
              title: senderName,
              body
            },
            android: {
              priority: "high",
              notification: {
                channelId: "lyvel_messages",
                tag: chatId
              }
            },
            data: {
              type: "CHAT_MESSAGE",
              chatId,
              messageId,
              senderId,
              senderName,
              body
            }
          });
        } catch (err) {
          const errCode = err?.code || "";
          if (
            errCode === "messaging/registration-token-not-registered" ||
            errCode === "messaging/invalid-registration-token"
          ) {
            await db.doc(`users/${recipientId}`).update({
              fcmToken: FieldValue.delete(),
              updatedAt: FieldValue.serverTimestamp()
            });
          } else {
            console.error(`Failed to send FCM to ${recipientId}:`, err);
          }
        }
      })
    );
  }
);
