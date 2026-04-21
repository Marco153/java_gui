package com.example.java_gui;

import android.content.Context;
import android.graphics.SurfaceTexture;
import android.opengl.GLES11Ext;
import android.opengl.GLES30;
import android.opengl.GLSurfaceView;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Surface;

import androidx.media3.common.Tracks;
import androidx.media3.exoplayer.ExoPlayer;

import androidx.media3.common.Player;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.exoplayer.ExoPlayer;

import androidx.media3.common.Format;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.Tracks;
import androidx.media3.common.VideoSize;
import androidx.media3.exoplayer.ExoPlayer;

public class VideoPlayerManager {
    public ExoPlayer player;
    public SurfaceTexture surfaceTexture;
    public Surface surface;
    public boolean frameAvailable = true;
    private int textureId;
    private float[] transformMatrix = new float[16];
    private volatile boolean isFrameAvailable = false;
    private Context context;
    private boolean isPlayerPrepared = false;

    // Video info storage
    private  VideoSize video_size;
    private int videoWidth = 0;
    private int videoHeight = 0;
    private float videoFrameRate = 0f;
    private long videoDurationMs = 0;
    private String videoMimeType = "";
    private boolean videoInfoAvailable = false;
    private boolean videoReady = false;

    public interface VideoFrameListener {
        void onFrameAvailable();
    }
    private VideoFrameListener frameListener;

    // Add listener for video info
    public interface VideoInfoListener {
        void onVideoInfoAvailable(int width, int height, float frameRate, long durationMs);
    }
    private VideoInfoListener videoInfoListener;

    // Separate constructor that doesn't create player immediately
    public VideoPlayerManager(Context context) {
        this.context = context;
        // Don't create player here - will be done on main thread separately
    }
    private String getErrorCodeName(int errorCode) {
        switch (errorCode) {
            case PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED:
                return "AUDIO_TRACK_INIT_FAILED";
            case PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED:
                return "AUDIO_TRACK_WRITE_FAILED";
            case PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW:
                return "BEHIND_LIVE_WINDOW";
            case PlaybackException.ERROR_CODE_DECODER_INIT_FAILED:
                return "DECODER_INIT_FAILED";
            case PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED:
                return "DECODER_QUERY_FAILED";
            case PlaybackException.ERROR_CODE_DECODING_FAILED:
                return "DECODING_FAILED";
            case PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED:
                return "DECODING_FORMAT_UNSUPPORTED";
            case PlaybackException.ERROR_CODE_DRM_CONTENT_ERROR:
                return "DRM_CONTENT_ERROR";
            case PlaybackException.ERROR_CODE_DRM_DEVICE_REVOKED:
                return "DRM_DEVICE_REVOKED";
            case PlaybackException.ERROR_CODE_DRM_DISALLOWED_OPERATION:
                return "DRM_DISALLOWED_OPERATION";
            case PlaybackException.ERROR_CODE_DRM_LICENSE_ACQUISITION_FAILED:
                return "DRM_LICENSE_ACQUISITION_FAILED";
            case PlaybackException.ERROR_CODE_DRM_PROVISIONING_FAILED:
                return "DRM_PROVISIONING_FAILED";
            case PlaybackException.ERROR_CODE_DRM_SCHEME_UNSUPPORTED:
                return "DRM_SCHEME_UNSUPPORTED";
            case PlaybackException.ERROR_CODE_DRM_SYSTEM_ERROR:
                return "DRM_SYSTEM_ERROR";
            case PlaybackException.ERROR_CODE_DRM_UNSPECIFIED:
                return "DRM_UNSPECIFIED";
            case PlaybackException.ERROR_CODE_FAILED_RUNTIME_CHECK:
                return "FAILED_RUNTIME_CHECK";
            case PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS:
                return "IO_BAD_HTTP_STATUS";
            case PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND:
                return "IO_FILE_NOT_FOUND";
            case PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE:
                return "IO_INVALID_HTTP_CONTENT_TYPE";
            case PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED:
                return "IO_NETWORK_CONNECTION_FAILED";
            case PlaybackException.ERROR_CODE_IO_NO_PERMISSION:
                return "IO_NO_PERMISSION";
            case PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE:
                return "IO_READ_POSITION_OUT_OF_RANGE";
            case PlaybackException.ERROR_CODE_IO_UNSPECIFIED:
                return "IO_UNSPECIFIED";
            case PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED:
                return "PARSING_CONTAINER_MALFORMED";
            case PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED:
                return "PARSING_CONTAINER_UNSUPPORTED";
            case PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED:
                return "PARSING_MANIFEST_MALFORMED";
            case PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED:
                return "PARSING_MANIFEST_UNSUPPORTED";
            case PlaybackException.ERROR_CODE_REMOTE_ERROR:
                return "REMOTE_ERROR";
            case PlaybackException.ERROR_CODE_TIMEOUT:
                return "TIMEOUT";
            case PlaybackException.ERROR_CODE_UNSPECIFIED:
                return "UNSPECIFIED";
            default:
                return "UNKNOWN_ERROR_CODE";
        }
    }

    // Call this from main thread BEFORE OpenGL starts
    public void createPlayerOnMainThread() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            throw new IllegalStateException("Must be called on main thread");
        }

        player = new ExoPlayer.Builder(context).build();
        player.setRepeatMode(Player.REPEAT_MODE_ONE);

        // Add listener for video events
        player.addListener(new Player.Listener() {
            @Override
            public void onPlayWhenReadyChanged(boolean playWhenReady, int reason) {
                Log.d("PLAYER", "playWhenReady: " + playWhenReady + " reason: " + reason);
            }
            @Override
            public void onPlayerError(PlaybackException error) {

                // Get detailed error information
                int errorCode = error.errorCode;
                String errorCodeName = getErrorCodeName(errorCode);

                Log.e("VideoPlayer", "Playback error: " + error.getMessage());
                Log.e("VideoPlayer", "Error code: " + errorCode + " (" + errorCodeName + ")");

                // Get cause if available
                if (error.getCause() != null) {
                    Log.e("VideoPlayer", "Caused by: " + error.getCause().getMessage());
                    error.getCause().printStackTrace();
                }
            }

            @Override
            public void onPlayerErrorChanged(PlaybackException error) {
                // Called when error changes (e.g., during recovery)
                if (error != null) {
                    Log.d("VideoPlayer", "Error changed: " + error.getMessage());
                }
            }
            @Override
            public void onPlaybackStateChanged(int playbackState) {
                String stateStr;
                switch (playbackState) {
                    case Player.STATE_IDLE: stateStr = "IDLE";
                    Log.i("PLAYER", "idle");
                    break;
                    case Player.STATE_BUFFERING: stateStr = "BUFFERING";
                        Log.i("PLAYER", "buffering");
                        videoReady = false;
                    break;
                    case Player.STATE_READY: stateStr = "READY";

                        videoWidth = video_size.width;
                        videoHeight = video_size.height;
                        Log.i("PLAYER", "ready");
                        break;
                    case Player.STATE_ENDED: stateStr = "ENDED";
                        Log.i("PLAYER", "player ended");
                        //player.seekTo(0);
                        break;
                    default: stateStr = "UNKNOWN";
                }
            }
            @Override
            public void onVideoSizeChanged(VideoSize videoSize) {
                video_size = videoSize ;

                android.util.Log.d("VideoPlayer", "Video size changed: " +
                        videoWidth + "x" + videoHeight);

                videoInfoAvailable = true;

                if (videoInfoListener != null) {
                    videoInfoListener.onVideoInfoAvailable(
                            videoWidth, videoHeight, videoFrameRate, videoDurationMs);
                }
            }

            @Override
            public void onTracksChanged(Tracks tracks) {
                extractVideoInfo(tracks);
            }
        });

        isPlayerPrepared = true;
    }

    public void createExternalTexture() {
        int[] textures = new int[1];
        GLES30.glGenTextures(1, textures, 0);
        textureId = textures[0];

        GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId);
        GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
                GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR);
        GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
                GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR);
        GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
                GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE);
        GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
                GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE);
        GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, 0);

        surfaceTexture = new SurfaceTexture(textureId);
        surfaceTexture.setOnFrameAvailableListener(new SurfaceTexture.OnFrameAvailableListener() {
            @Override
            public void onFrameAvailable(SurfaceTexture st) {
                isFrameAvailable = true;
                if (frameListener != null) {
                    frameListener.onFrameAvailable();
                }
                ;

            }

        }, new Handler(Looper.getMainLooper()));

        surface = new Surface(surfaceTexture);
    }

    // Call this from GL thread to set the surface AFTER player is created
    public void attachSurfaceToPlayer() {
        if (player == null) {
            android.util.Log.e("VideoPlayer", "Player not created yet!");
            return;
        }
        Log.i("ATTACH", "attaching to surface");

        // Must post to main thread to set surface
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                if (player != null) {
                    player.setVideoSurface(surface);

                    // Try to get info from current tracks if already available
                    extractVideoInfo(player.getCurrentTracks());
                }
            }
        });
    }

    /**
     * Extract video information from tracks
     */
    private void extractVideoInfo(Tracks tracks) {
        if (tracks == null) return;

        for (Tracks.Group trackGroup : tracks.getGroups()) {
            for (int i = 0; i < trackGroup.length; i++) {
                if (trackGroup.isTrackSelected(i)) {
                    Format format = trackGroup.getTrackFormat(i);

                    // Check if this is a video track
                    if (format != null && format.sampleMimeType != null &&
                            format.sampleMimeType.startsWith("video/")) {

                        videoWidth = format.width;
                        videoHeight = format.height;
                        videoFrameRate = format.frameRate;
                        videoMimeType = format.sampleMimeType;

                        android.util.Log.d("VideoPlayer", "Video info - Width: " + videoWidth +
                                ", Height: " + videoHeight +
                                ", FrameRate: " + videoFrameRate +
                                ", MIME: " + videoMimeType);

                        videoInfoAvailable = true;

                        // Notify listener
                        if (videoInfoListener != null) {
                            videoInfoListener.onVideoInfoAvailable(
                                    videoWidth, videoHeight, videoFrameRate, videoDurationMs);
                        }

                        break;
                    }
                }
            }
        }
    }

    public void setVideoUri(final android.net.Uri uri) {
        if (player == null) return;

        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                if (player != null) {
                    player.clearMediaItems();
                    MediaItem mediaItem = MediaItem.fromUri(uri);
                    player.setMediaItem(mediaItem);
                    player.seekTo(0);
                    player.prepare();
                    player.play();
                }
            }
        });
    }

    /**
     * Set video with custom MediaItem (for more control)
     */
    public void setMediaItem(final MediaItem mediaItem) {
        if (player == null) return;

        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                if (player != null) {
                    player.setMediaItem(mediaItem);
                    player.prepare();
                }
            }
        });
    }

    public void play() {
        if (player == null) return;

        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                if (player != null) {
                    player.play();
                }
            }
        });
    }

    public void pause() {
        if (player == null) return;

        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                if (player != null) {
                    player.pause();
                }
            }
        });
    }

    public void seekTo(final long positionMs) {
        if (player == null) return;

        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                if (player != null) {
                    player.seekTo(positionMs);
                }
            }
        });
    }

    public boolean updateTexture() {
        try {
            surfaceTexture.updateTexImage();
            surfaceTexture.getTransformMatrix(transformMatrix);
        } catch (Exception e) {
            // ignore if no frame yet
        }
        return false;
    }

    public int getTextureId() {
        return textureId;
    }

    public float[] getTransformMatrix() {
        return transformMatrix;
    }

    public void setFrameListener(VideoFrameListener listener) {
        this.frameListener = listener;
    }

    public void setVideoInfoListener(VideoInfoListener listener) {
        this.videoInfoListener = listener;
    }

    // Public getters for video info
    public int getVideoWidth() {
        return videoWidth;
    }

    public int getVideoHeight() {
        return videoHeight;
    }

    public float getVideoFrameRate() {
        return videoFrameRate;
    }

    public long getVideoDurationMs() {
        return videoDurationMs;
    }

    public String getVideoMimeType() {
        return videoMimeType;
    }

    public boolean isVideoInfoAvailable() {
        return videoInfoAvailable;
    }

    /**
     * Get current playback position
     */
    public long getCurrentPosition() {
        if (player == null) return 0;
        return player.getCurrentPosition();
    }

    /**
     * Get buffered position
     */
    public long getBufferedPosition() {
        if (player == null) return 0;
        return player.getBufferedPosition();
    }

    /**
     * Check if player is playing
     */
    public boolean isPlaying() {
        if (player == null) return false;
        return player.isPlaying();
    }

    /**
     * Get video aspect ratio
     */
    public float getVideoAspectRatio() {
        if (videoWidth > 0 && videoHeight > 0) {
            return (float) videoWidth / (float) videoHeight;
        }
        return 1.0f;
    }

    /**
     * Get video info as formatted string
     */
    public String getVideoInfoString() {
        if (!videoInfoAvailable) {
            return "Video info not available";
        }

        return String.format("Resolution: %dx%d\nFrame Rate: %.2f fps\nDuration: %d ms\nFormat: %s",
                videoWidth, videoHeight, videoFrameRate, videoDurationMs, videoMimeType);
    }

    public void release() {
        // Post to main thread for release too
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                if (player != null) {
                    player.release();
                    player = null;
                }
            }
        });

        if (surface != null) {
            surface.release();
            surface = null;
        }
        if (surfaceTexture != null) {
            Log.i("VIDEO", "surface texture release");
            surfaceTexture.release();
            surfaceTexture = null;
        }
    }
}

