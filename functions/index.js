const { onRequest } = require("firebase-functions/v2/https");
const { onDocumentDeleted } = require("firebase-functions/v2/firestore");
const { defineSecret } = require("firebase-functions/params");
const admin = require("firebase-admin");
const cloudinary = require("cloudinary").v2;

admin.initializeApp();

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
    database: "ai-studio-android-lyvel-f0cb11f3-546d-4b66-9567-19187502bc57",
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
