LOCAL_PATH := $(call my-dir)

ifeq ($(TARGET_DEVICE),bangkk)

GCAM_APK := $(call intermediates-dir-for,PACKAGING,gcam_libs)/GoogleCamera.apk
GCAM_LIB_DIR := $(TARGET_OUT_PRODUCT)/app/GoogleCamera/lib/arm64

GCAM_LIBS := \
    libRSSupport.so \
    libannexbtoavcc.so \
    libbrotli.so \
    libc++_shared.so \
    libcyclops.so \
    libeglimage.so \
    libfilterframework_jni.so \
    libgcastartup.so \
    libhalide_hexagon_host.so \
    libhotshot_object_detector_jni.so \
    libimage.so \
    libl2l_video_processor_utils_jni.so \
    liblightcycle.so \
    libnative.so \
    libnative_crash_handler_jni.so \
    libnative_utils_android.so \
    liboliveoil.so \
    libopencv_java4.so \
    libpairipcore.so \
    librampatcher.so \
    librs.median.so \
    librsjni_androidx.so \
    libsaliency_predictor_jni.so \
    libsmartcapture_native.so \
    libspeechenhancer_jni_avenhrealtimenative.so

GCAM_INSTALLED_LIBS := $(addprefix $(GCAM_LIB_DIR)/,$(GCAM_LIBS))

$(GCAM_APK): $(sort $(wildcard $(LOCAL_PATH)/GoogleCamera.apk.part*))
	@mkdir -p $(dir $@)
	$(hide) cat $^ > $@

$(GCAM_INSTALLED_LIBS): $(GCAM_LIB_DIR)/%: $(GCAM_APK)
	@mkdir -p $(dir $@)
	$(hide) unzip -p $< lib/arm64-v8a/$(@F) > $@

ALL_DEFAULT_INSTALLED_MODULES += $(GCAM_INSTALLED_LIBS)

endif
