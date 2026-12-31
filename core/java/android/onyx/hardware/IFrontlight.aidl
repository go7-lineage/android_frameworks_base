package android.onyx.hardware;

/** @hide */
interface IFrontlight {
    int getBrightness();
    void setBrightness(int level);
    int getWarmth();
    void setWarmth(int level);
}
